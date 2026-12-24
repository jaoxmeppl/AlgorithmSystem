// All visible texts come from one language file that Java uses too.
let templates = {};

export async function loadTexts(language) {
  const response = await fetch(`/lang/${language}.json`);
  templates = await response.json();
}

export function t(key, ...values) {
  const template = templates[key];
  if (template === undefined) {
    throw new Error(`missing text ${key}`);
  }
  return template.replace(/\{(\d)\}/g, (match, index) => String(values[Number(index)]));
}

/** Endings of all keys with this prefix, in the order of the file. */
export function keysWith(prefix) {
  return Object.keys(templates).filter((key) => key.startsWith(prefix)).map((key) => key.slice(prefix.length));
}
