import { useEffect, useState } from "react";

function App() {
  const [backendStatus, setBackendStatus] = useState("Checking backend...");

  useEffect(() => {
    fetch("/api/health")
      .then((response) => {
        if (!response.ok) {
          throw new Error(`Backend returned ${response.status}`);
        }
        return response.json();
      })
      .then((data) => setBackendStatus(`Backend status: ${data.status}`))
      .catch(() => setBackendStatus("Backend unavailable. Start the Spring Boot server."));
  }, []);

  return (
    <main className="app">
      <section className="welcome-card" aria-labelledby="page-title">
        <p className="eyebrow">Academic ERP</p>
        <h1 id="page-title">Student Details Modify</h1>
        <p className="description">
          The React frontend is ready. Student editing will be added in the next step.
        </p>
        <p className="backend-status" role="status">
          {backendStatus}
        </p>
      </section>
    </main>
  );
}

export default App;
