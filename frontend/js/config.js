const isLocalHost =
  window.location.hostname === "localhost" ||
  window.location.hostname === "127.0.0.1";

function normalizeApiBase(rawUrl) {
  const cleaned = String(rawUrl || "").trim().replace(/\/+$/, "");
  if (!cleaned) return "";
  return cleaned.endsWith("/api") ? cleaned : `${cleaned}/api`;
}

export const API_BASE =
  normalizeApiBase(window.BRIEFREADY_API_BASE) ||
  (isLocalHost ? "http://localhost:8080/api" : "/api");
