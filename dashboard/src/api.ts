const AUTH_URL = "http://localhost:8083/api/auth";
const TICKETS_URL = "http://localhost:8081/api/tickets";

export type AuthResponse = { token: string; tenantId: string; role: string };
export type Ticket = {
  id: string; tenantId: string; customerEmail: string; subject: string; body: string;
  status: string; intent: string | null; priority: string | null;
  sentiment: string | null; classifiedBy: string | null; createdAt: string;
};

export async function login(email: string, password: string): Promise<AuthResponse> {
  const res = await fetch(`${AUTH_URL}/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email, password }),
  });
  if (!res.ok) throw new Error("Login failed");
  return res.json();
}

export async function fetchTickets(token: string): Promise<Ticket[]> {
  const res = await fetch(TICKETS_URL, { headers: { Authorization: `Bearer ${token}` } });
  if (!res.ok) throw new Error("Failed to load tickets");
  return res.json();
}

export async function createTicket(
  token: string,
  ticket: { customerEmail: string; subject: string; body: string }
) {
  const res = await fetch(TICKETS_URL, {
    method: "POST",
    headers: { "Content-Type": "application/json", Authorization: `Bearer ${token}` },
    body: JSON.stringify(ticket),
  });
  if (!res.ok) throw new Error("Failed to create ticket");
  return res.json();
}
