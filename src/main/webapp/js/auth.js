// auth.js
/*
// Get API key (or session token) from localStorage
function getApiKey() {
  return localStorage.getItem("apiKey");
}

// Save API key (after login)
function setApiKey(key) {
  localStorage.setItem("apiKey", key);
}

// Clear key on logout
function clearApiKey() {
  localStorage.removeItem("apiKey");
}
*/

const API_KEY = "APIKEY123456789";

async function apiFetch(url, options = {}) {
  options.headers = {
    ...(options.headers || {}),
    "X-API-KEY": API_KEY,
    "Content-Type": "application/json"
  };
  const resp = await fetch(url, options);
  if (resp.status === 403) {
    window.location.href = "index.html"; // go back to login if forbidden
    return;
  }
  return resp.json();
}

