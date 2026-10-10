import { useState } from "react";
import { login } from "./api";

// A React component is just a function that returns JSX (HTML-like syntax).
// useState gives a variable that, when changed, makes React re-render this component.
export function Login({ onLoggedIn }: { onLoggedIn: (token: string) => void }) {
  const [email, setEmail] = useState("agent@demo.co");
  const [password, setPassword] = useState("password123");
  const [error, setError] = useState<string | null>(null);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault(); // stop the browser's default full-page form submit
    try {
      const { token } = await login(email, password);
      onLoggedIn(token); // hand the token up to App
    } catch {
      setError("Invalid email or password");
    }
  }

  return (
    <form onSubmit={handleSubmit} style={{ maxWidth: 320, margin: "80px auto" }}>
      <h2>SupportPilot login</h2>
      <input value={email} onChange={(e) => setEmail(e.target.value)}
             placeholder="Email" style={{ display: "block", width: "100%", marginBottom: 8 }} />
      <input value={password} onChange={(e) => setPassword(e.target.value)} type="password"
             placeholder="Password" style={{ display: "block", width: "100%", marginBottom: 8 }} />
      <button type="submit">Log in</button>
      {error && <p style={{ color: "red" }}>{error}</p>}
    </form>
  );
}
