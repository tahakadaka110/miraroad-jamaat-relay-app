import React, { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import logger from "./utils/logger";
import "./Login.css";

function Login() {
  const [itsNumber, setItsNumber] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();
  const apiUrl = process.env.REACT_APP_API_BASE_URL;
  const registrationEnabled = process.env.REACT_APP_REGISTRATION_ENABLED === 'true';

  // Check if user is already authenticated
  useEffect(() => {
    const token = localStorage.getItem("token");
    if (token) {
      navigate("/dashboard", { replace: true });
    }
  }, [navigate]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError("");

    const sanitizedITS = itsNumber.trim();

    try {
      const res = await fetch(`${apiUrl}/login`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({ itsNumber: sanitizedITS }),
      });

      const data = await res.json();

      if (data.success) {
        localStorage.setItem("token", data.token);
        navigate("/dashboard");
      } else {
        setError(data.message || "Login failed.");
      }
    } catch (err) {
      logger.error("Login error:", err);
      setError("Login failed. Please try again.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="login-container">
      <div className="login-box">
        <h3 className="login-title">Relay Portal</h3>
        <p className="login-subtitle">ITS Login</p>
        <form onSubmit={handleSubmit}>
          <input
            type="text"
            placeholder="Enter ITS Number"
            value={itsNumber}
            onChange={(e) => setItsNumber(e.target.value)}
            required
          />
          <div className="button-group">
            <button type="submit" className="btn-primary" disabled={loading || !itsNumber.trim()}>
              {loading ? "Logging in..." : "Login"}
            </button>
          </div>
          {loading && <div className="spinner"></div>}
          {error && <p className="error">{error}</p>}
        </form>

        {/* Registration Link */}
        {registrationEnabled && (
          <div className="registration-link">
            <p>Don't have access?</p>
            <button
              type="button"
              className="btn-link"
              onClick={() => navigate('/register')}
            >
              Request Access
            </button>
          </div>
        )}
      </div>
    </div>
  );
}

export default Login;