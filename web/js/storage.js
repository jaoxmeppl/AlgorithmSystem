// Remembers small things such as the color theme. Blocked storage is not an error.
export function remember(key, value) {
  try {
    localStorage.setItem(key, value);
  } catch {
    // The program works without it
  }
}

export function recall(key) {
  try {
    return localStorage.getItem(key);
  } catch {
    return null;
  }
}
