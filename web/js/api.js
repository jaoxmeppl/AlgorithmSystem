import { button, h } from './dom.js';
import { t } from './texts.js';

const LOADING_DELAY = 300;
const token = document.querySelector('meta[name="session-token"]').content;
let pending = 0;

/** An answer with an error status; field names the input that caused it. */
export class ApiError extends Error {
  constructor(status, body) {
    super(body.message);
    this.status = status;
    this.code = body.code;
    this.field = body.field;
  }
}

/** The Java program does not answer. The banner already tells the user. */
export class ServerGone extends Error {}

export const get = (path) => request(path, { method: 'GET' });

export const post = (path, body) => request(path, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json', 'X-Session-Token': token },
  body: JSON.stringify(body),
});

async function request(path, options) {
  const loading = document.getElementById('loading');
  pending += 1;
  const timer = setTimeout(() => {
    loading.textContent = t('ui.loading');
    loading.hidden = false;
  }, LOADING_DELAY);
  try {
    const response = await fetch(path, options);
    const body = await response.json();
    clearBanner();
    if (response.ok) {
      return body;
    }
    if (body.code === 'INVALID_TOKEN') {
      showBanner(t('ui.tokenBanner'), null, button(t('ui.reload'), () => location.reload(), 'primary'));
    }
    throw new ApiError(response.status, body);
  } catch (error) {
    if (error instanceof ApiError) {
      throw error;
    }
    showBanner(t('ui.serverGone'), t('ui.startCommands'), button(t('ui.retry'), () => location.reload(), 'primary'));
    throw new ServerGone(t('ui.serverGone'));
  } finally {
    clearTimeout(timer);
    pending -= 1;
    if (pending === 0) {
      loading.hidden = true;
    }
  }
}

function showBanner(text, code, action) {
  document.getElementById('banner').replaceChildren(
    h('p', {}, text), ...(code ? [h('pre', {}, code)] : []), action);
}

function clearBanner() {
  document.getElementById('banner').replaceChildren();
}
