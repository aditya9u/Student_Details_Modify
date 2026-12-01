import { useEffect, useMemo, useState } from "react";

async function api(path, options = {}) {
  const method = options.method || "GET";
  const headers = new Headers(options.headers || {});

  if (method !== "GET" && method !== "HEAD") {
    const csrfResponse = await fetch("/api/auth/csrf", { credentials: "include" });
    if (!csrfResponse.ok) {
      throw new Error("Unable to prepare a secure request. Reload the page and try again.");
    }
    const csrf = await csrfResponse.json();
    headers.set("X-XSRF-TOKEN", csrf.token);
  }

  if (options.body && !(options.body instanceof FormData)) {
    headers.set("Content-Type", "application/json");
  }

  const response = await fetch(path, {
    ...options,
    method,
    headers,
    credentials: "include",
  });

  if (response.status === 204) {
    return null;
  }

  const contentType = response.headers.get("content-type") || "";
  const isJson = contentType.includes("application/json") || contentType.includes("+json");
  const body = isJson ? await response.json() : null;
  if (!response.ok) {
    const message = body?.message || body?.detail || body?.title || `Request failed (${response.status}).`;
    const fields = body?.fieldErrors ? Object.values(body.fieldErrors).join(" ") : "";
    const endpoint = response.status >= 500 ? ` (${method} ${path})` : "";
    throw new Error(`${fields ? `${message} ${fields}` : message}${endpoint}`);
  }
  return body;
}

function studentName(student) {
  return `${student.firstName} ${student.lastName}`.trim();
}

function formFromStudent(student) {
  return {
    rollNumber: student.rollNumber || "",
    firstName: student.firstName || "",
    lastName: student.lastName || "",
    email: student.email || "",
    cgpa: student.cgpa ?? "",
    totalCredits: student.totalCredits ?? 0,
    graduationYear: student.graduationYear ?? "",
    domainId: student.domainId ?? "",
    specialisationId: student.specialisationId ?? "",
    placementId: student.placementId ?? "",
  };
}

function App() {
  const [user, setUser] = useState(null);
  const [student, setStudent] = useState(null);
  const [students, setStudents] = useState([]);
  const [domains, setDomains] = useState([]);
  const [specialisations, setSpecialisations] = useState([]);
  const [placements, setPlacements] = useState([]);
  const [form, setForm] = useState(null);
  const [search, setSearch] = useState("");
  const [photo, setPhoto] = useState(null);
  const [busy, setBusy] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [photoPreview, setPhotoPreview] = useState(null);

  useEffect(() => {
    let active = true;
    api("/api/auth/me")
      .then(async (signedInUser) => {
        if (!active) return;
        setUser(signedInUser);

        if (signedInUser.role === "ADMIN") {
          const [allStudents, domainOptions, specialisationOptions, placementOptions] =
            await Promise.all([
              api("/api/students"),
              api("/api/domains"),
              api("/api/specialisations"),
              api("/api/placements"),
            ]);
          if (!active) return;
          setStudents(allStudents);
          setDomains(domainOptions);
          setSpecialisations(specialisationOptions);
          setPlacements(placementOptions);
          if (allStudents.length > 0) setStudent(allStudents[0]);
        } else {
          const ownStudent = await api("/api/students/me");
          if (!active) return;
          setStudent(ownStudent);
        }
      })
      .catch((requestError) => {
        if (active && !String(requestError.message).includes("Sign in with Google")) {
          setError(requestError.message);
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    setForm(student ? formFromStudent(student) : null);
    setPhoto(null);
    setNotice("");
  }, [student]);

  useEffect(() => {
    if (!photo) {
      setPhotoPreview(student?.photographUrl || null);
      return undefined;
    }
    const previewUrl = URL.createObjectURL(photo);
    setPhotoPreview(previewUrl);
    return () => URL.revokeObjectURL(previewUrl);
  }, [photo, student?.photographUrl]);

  const visibleStudents = useMemo(() => {
    const query = search.trim().toLowerCase();
    if (!query) return students;
    return students.filter((item) =>
      [studentName(item), item.rollNumber, item.email]
        .join(" ")
        .toLowerCase()
        .includes(query),
    );
  }, [search, students]);

  async function saveDetails(event) {
    event.preventDefault();
    if (!student || !form) return;
    setBusy(true);
    setError("");
    setNotice("");
    try {
      let updated;
      if (user.role === "ADMIN") {
        updated = await api(`/api/students/${student.id}`, {
          method: "PUT",
          body: JSON.stringify({
            ...form,
            cgpa: form.cgpa === "" ? null : Number(form.cgpa),
            totalCredits: Number(form.totalCredits),
            graduationYear: form.graduationYear === "" ? null : Number(form.graduationYear),
            domainId: Number(form.domainId),
            specialisationId: form.specialisationId === "" ? null : Number(form.specialisationId),
            placementId: form.placementId === "" ? null : Number(form.placementId),
          }),
        });
        setStudents((current) => current.map((item) => (item.id === updated.id ? updated : item)));
      } else {
        updated = await api("/api/students/me", {
          method: "PATCH",
          body: JSON.stringify({
            firstName: form.firstName,
            lastName: form.lastName,
            email: form.email,
          }),
        });
      }
      setStudent(updated);
      setNotice("Student details saved.");
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusy(false);
    }
  }

  async function uploadPhoto() {
    if (!photo || !student) return;
    setBusy(true);
    setError("");
    setNotice("");
    try {
      const body = new FormData();
      body.append("photo", photo);
      const updated = await api(`/api/students/${student.id}/photo`, {
        method: "PUT",
        body,
      });
      setStudent(updated);
      if (user.role === "ADMIN") {
        setStudents((current) => current.map((item) => (item.id === updated.id ? updated : item)));
      }
      setPhoto(null);
      setNotice("Photograph updated.");
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusy(false);
    }
  }

  async function signOut() {
    setBusy(true);
    setError("");
    try {
      await api("/api/auth/logout", { method: "POST" });
      window.location.reload();
    } catch (requestError) {
      setError(requestError.message);
      setBusy(false);
    }
  }

  function updateField(event) {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
  }

  if (loading) {
    return (
      <main className="screen-center">
        <p role="status">Loading your secure student workspace...</p>
      </main>
    );
  }

  if (!user) {
    const loginFailed = new URLSearchParams(window.location.search).get("login") === "failed";
    return (
      <main className="login-layout">
        <section className="login-panel">
          <div className="brand-mark" aria-hidden="true">S</div>
          <p className="eyebrow">Academic records</p>
          <h1>Student Details</h1>
          <p className="intro">
            Securely review and update student information, with access based on your account role.
          </p>
          {loginFailed && (
            <p className="alert alert-error" role="alert">
              This Google account is not authorized. Sign in with your assigned account.
            </p>
          )}
          {error && <p className="alert alert-error" role="alert">{error}</p>}
          <a className="primary-button google-button" href="/oauth2/authorization/google">
            <span className="google-g" aria-hidden="true">G</span>
            Continue with Google
          </a>
          <p className="login-footnote">
            Admin and student access use separate, administrator-configured Google accounts.
          </p>
        </section>
        <aside className="login-aside">
          <div className="aside-content">
            <span className="aside-kicker">Student records</span>
            <h2>One place for accurate academic details.</h2>
            <p>
              Administrators manage complete records. Students can safely update their own contact
              details and photograph.
            </p>
          </div>
          <span className="aside-number" aria-hidden="true">01</span>
        </aside>
      </main>
    );
  }

  const admin = user.role === "ADMIN";
  const selectedPlacement = student?.placementId && !placements.some((item) => item.id === student.placementId);

  return (
    <main className="workspace">
      <header className="topbar">
        <a className="wordmark" href="/" aria-label="Student Details home">
          <span className="brand-mark small" aria-hidden="true">S</span>
          <span>Student Details</span>
        </a>
        <div className="account-area">
          <div className="account-copy">
            <span className="account-role">{admin ? "Administrator" : "Student"}</span>
            <span className="account-email">{user.email}</span>
          </div>
          <button className="sign-out-button" onClick={signOut} disabled={busy}>
            Sign out
          </button>
        </div>
      </header>

      <section className="page-heading">
        <div>
          <p className="eyebrow">{admin ? "Administration" : "My account"}</p>
          <h1>{admin ? "Student records" : "Your student profile"}</h1>
          <p className="subheading">
            {admin
              ? "Review and maintain student information and academic details."
              : "Keep your contact details and photograph up to date."}
          </p>
        </div>
        <span className="role-pill">{admin ? "ADMIN ACCESS" : "STUDENT ACCESS"}</span>
      </section>

      <div className={`content-grid ${admin ? "with-sidebar" : ""}`}>
        {admin && (
          <aside className="student-sidebar" aria-label="Student record list">
            <div className="sidebar-heading">
              <div>
                <h2>All students</h2>
                <span>{students.length} records</span>
              </div>
            </div>
            <label className="search-field">
              <span className="sr-only">Search students</span>
              <input
                type="search"
                placeholder="Search name or roll number"
                value={search}
                onChange={(event) => setSearch(event.target.value)}
              />
            </label>
            <div className="student-list">
              {visibleStudents.map((item) => (
                <button
                  type="button"
                  className={`student-list-item ${student?.id === item.id ? "active" : ""}`}
                  key={item.id}
                  onClick={() => {
                    setStudent(item);
                    setError("");
                  }}
                  aria-current={student?.id === item.id ? "true" : undefined}
                >
                  <span className="student-avatar" aria-hidden="true">
                    {item.firstName?.charAt(0)}{item.lastName?.charAt(0)}
                  </span>
                  <span className="list-item-copy">
                    <strong>{studentName(item)}</strong>
                    <span>{item.rollNumber}</span>
                  </span>
                  <span className="list-chevron" aria-hidden="true">&gt;</span>
                </button>
              ))}
              {visibleStudents.length === 0 && (
                <p className="empty-list">No matching student records.</p>
              )}
            </div>
          </aside>
        )}

        <section className="editor-panel" aria-label="Student details editor">
          {!student || !form ? (
            <div className="empty-state">
              <span className="empty-icon" aria-hidden="true">S</span>
              <h2>{admin ? "No student selected" : "Student record unavailable"}</h2>
              <p>
                {admin
                  ? "Choose a record from the list to view and edit its details."
                  : "Your Google account is not linked to a student record. Contact an administrator."}
              </p>
              {error && <p className="alert alert-error" role="alert">{error}</p>}
            </div>
          ) : (
            <>
              <div className="record-heading">
                <div>
                  <p className="eyebrow">{admin ? "Record editor" : "Personal information"}</p>
                  <h2>{studentName(student)}</h2>
                  <p className="record-id">Student ID {student.id} | {student.rollNumber}</p>
                </div>
                <span className="record-status"><span /> Active record</span>
              </div>

              {error && <p className="alert alert-error" role="alert">{error}</p>}
              {notice && <p className="alert alert-success" role="status">{notice}</p>}

              <div className="photo-card">
                <div className="photo-frame">
                  {photoPreview ? (
                    <img src={photoPreview} alt={`Photograph of ${studentName(student)}`} />
                  ) : (
                    <span aria-hidden="true">
                      {student.firstName?.charAt(0)}{student.lastName?.charAt(0)}
                    </span>
                  )}
                </div>
                <div className="photo-info">
                  <strong>Student photograph</strong>
                  <p>PNG or JPEG | maximum 5 MB</p>
                  <div className="photo-actions">
                    <label className="secondary-button upload-picker">
                      Choose image
                      <input
                        type="file"
                        accept="image/png,image/jpeg"
                        onChange={(event) => {
                          const selectedFile = event.target.files?.[0] || null;
                          setPhoto(selectedFile);
                          setError("");
                        }}
                      />
                    </label>
                    {photo && (
                      <button
                        type="button"
                        className="text-button"
                        onClick={() => setPhoto(null)}
                      >
                        Cancel
                      </button>
                    )}
                    {photo && (
                      <button
                        type="button"
                        className="primary-button small-button"
                        onClick={uploadPhoto}
                        disabled={busy}
                      >
                        {busy ? "Uploading..." : "Upload photo"}
                      </button>
                    )}
                  </div>
                </div>
              </div>

              <form className="details-form" onSubmit={saveDetails}>
                <div className="section-title">
                  <h3>Personal details</h3>
                  {!admin && <span>You can update these fields</span>}
                </div>
                <div className="form-grid">
                  {admin && (
                    <Field
                      label="Roll number"
                      name="rollNumber"
                      value={form.rollNumber}
                      onChange={updateField}
                      required
                      maxLength={20}
                    />
                  )}
                  <Field
                    label="First name"
                    name="firstName"
                    value={form.firstName}
                    onChange={updateField}
                    required
                    maxLength={100}
                  />
                  <Field
                    label="Last name"
                    name="lastName"
                    value={form.lastName}
                    onChange={updateField}
                    required
                    maxLength={100}
                  />
                  <Field
                    label="Contact email"
                    name="email"
                    type="email"
                    value={form.email}
                    onChange={updateField}
                    required
                    maxLength={254}
                  />
                </div>

                <div className="section-title academic-title">
                  <h3>Academic details</h3>
                  {!admin && <span>Managed by your administrator</span>}
                </div>
                <div className="form-grid">
                  <Field
                    label="Domain"
                    name="domainId"
                    value={form.domainId}
                    onChange={updateField}
                    disabled={!admin}
                    required={admin}
                    select
                  >
                    <option value="">Select a domain</option>
                    {domains.map((domain) => (
                      <option key={domain.id} value={domain.id}>{domain.program}</option>
                    ))}
                    {!admin && <option value={student.domainId}>{student.domain}</option>}
                  </Field>
                  {admin ? (
                    <>
                      <Field
                        label="Specialisation"
                        name="specialisationId"
                        value={form.specialisationId}
                        onChange={updateField}
                        select
                      >
                        <option value="">None selected</option>
                        {specialisations.map((item) => (
                          <option key={item.id} value={item.id}>{item.name}</option>
                        ))}
                      </Field>
                      <Field
                        label="CGPA"
                        name="cgpa"
                        type="number"
                        value={form.cgpa}
                        onChange={updateField}
                        min="0"
                        max="10"
                        step="0.01"
                      />
                      <Field
                        label="Total credits"
                        name="totalCredits"
                        type="number"
                        value={form.totalCredits}
                        onChange={updateField}
                        min="0"
                        step="1"
                        required
                      />
                      <Field
                        label="Graduation year"
                        name="graduationYear"
                        type="number"
                        value={form.graduationYear}
                        onChange={updateField}
                        min="1900"
                        max="2100"
                        step="1"
                      />
                      <Field
                        label="Placement"
                        name="placementId"
                        value={form.placementId}
                        onChange={updateField}
                        select
                      >
                        <option value="">None linked</option>
                        {selectedPlacement && (
                          <option value={student.placementId}>Current placement #{student.placementId}</option>
                        )}
                        {placements.map((item) => (
                          <option key={item.id} value={item.id}>{item.label}</option>
                        ))}
                      </Field>
                    </>
                  ) : (
                    <>
                      <ReadOnlyField label="Specialisation" value={student.specialisation || "-"} />
                      <ReadOnlyField label="CGPA" value={student.cgpa ?? "-"} />
                      <ReadOnlyField label="Total credits" value={student.totalCredits} />
                      <ReadOnlyField label="Graduation year" value={student.graduationYear ?? "-"} />
                    </>
                  )}
                </div>

                <div className="form-footer">
                  <p>{admin ? "Changes are saved to the student record." : "Only your contact details and photograph can be changed."}</p>
                  <button className="primary-button save-button" type="submit" disabled={busy}>
                    {busy ? "Saving..." : "Save details"}
                  </button>
                </div>
              </form>
            </>
          )}
        </section>
      </div>
      <footer className="page-footer">Student Details Modify <span>|</span> Secure academic records</footer>
    </main>
  );
}

function Field({
  label,
  name,
  value,
  onChange,
  type = "text",
  disabled = false,
  select = false,
  children,
  ...attributes
}) {
  return (
    <label className={`field ${disabled ? "field-disabled" : ""}`}>
      <span>{label}</span>
      {select ? (
        <select name={name} value={value} onChange={onChange} disabled={disabled} {...attributes}>
          {children}
        </select>
      ) : (
        <input
          name={name}
          type={type}
          value={value}
          onChange={onChange}
          disabled={disabled}
          {...attributes}
        />
      )}
    </label>
  );
}

function ReadOnlyField({ label, value }) {
  return (
    <div className="field field-disabled">
      <span>{label}</span>
      <div className="read-only-value">{value}</div>
    </div>
  );
}

export default App;
