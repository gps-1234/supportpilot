import { useEffect, useState } from "react";
import { createTicket, fetchTickets, type Ticket } from "./api";

export function Dashboard({ token, onLogout }: { token: string; onLogout: () => void }) {
  const [tickets, setTickets] = useState<Ticket[]>([]);
  const [subject, setSubject] = useState("");
  const [body, setBody] = useState("");

  async function refresh() {
    setTickets(await fetchTickets(token));
  }

  // useEffect runs after render. Here: load once, then poll every 3s.
  // Real-time push (WebSockets) is a nice upgrade for a later phase; polling is simpler to start with.
  useEffect(() => {
    refresh();
    const interval = setInterval(refresh, 3000);
    return () => clearInterval(interval); // cleanup when the component unmounts
  }, []);

  async function handleCreate(e: React.FormEvent) {
    e.preventDefault();
    await createTicket(token, { customerEmail: "customer@example.com", subject, body });
    setSubject("");
    setBody("");
    refresh();
  }

  return (
    <div style={{ maxWidth: 700, margin: "40px auto" }}>
      <div style={{ display: "flex", justifyContent: "space-between" }}>
        <h2>Tickets</h2>
        <button onClick={onLogout}>Log out</button>
      </div>

      <form onSubmit={handleCreate} style={{ marginBottom: 24 }}>
        <input value={subject} onChange={(e) => setSubject(e.target.value)}
               placeholder="Subject" required style={{ width: "100%", marginBottom: 8 }} />
        <textarea value={body} onChange={(e) => setBody(e.target.value)}
                  placeholder="Message" required style={{ width: "100%", marginBottom: 8 }} />
        <button type="submit">Create ticket</button>
      </form>

      <table width="100%" cellPadding={6}>
        <thead>
          <tr><th align="left">Subject</th><th>Intent</th><th>Priority</th><th>Sentiment</th><th>Status</th></tr>
        </thead>
        <tbody>
          {/* .map turns the array of tickets into an array of <tr> elements; key helps React track rows */}
          {tickets.map((t) => (
            <tr key={t.id}>
              <td>{t.subject}</td>
              <td>{t.intent ?? "-"}</td>
              <td>{t.priority ?? "-"}</td>
              <td>{t.sentiment ?? "-"}</td>
              <td>{t.status}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
