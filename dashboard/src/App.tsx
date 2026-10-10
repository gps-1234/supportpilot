import { useState } from "react";
import { Login } from "./Login";
import { Dashboard } from "./Dashboard";

export default function App() {
  // Persist the token in localStorage so a page refresh doesn't log you out.
  // Trade-off: a token in localStorage is readable by any JS on the page (XSS risk).
  // Fine for a portfolio project; a production app would use an httpOnly cookie instead.
  const [token, setToken] = useState<string | null>(localStorage.getItem("token"));

  function handleLogin(t: string) {
    localStorage.setItem("token", t);
    setToken(t);
  }
  function handleLogout() {
    localStorage.removeItem("token");
    setToken(null);
  }

  return token ? <Dashboard token={token} onLogout={handleLogout} /> : <Login onLoggedIn={handleLogin} />;
}
