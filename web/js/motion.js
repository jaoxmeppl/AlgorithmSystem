import { recall, remember } from './storage.js';

// One place decides whether anything moves: the system setting always wins over the switch.
const reduced = matchMedia('(prefers-reduced-motion: reduce)');
let enabled = recall('animations') !== 'off';

export const motionOn = () => enabled && !reduced.matches;

export const motionForcedOff = () => reduced.matches;

export function setMotion(on) {
  enabled = on;
  remember('animations', on ? 'on' : 'off');
  applyMotion();
}

export function applyMotion() {
  document.documentElement.classList.toggle('still', !motionOn());
}

const easeInOut = (p) => (p < 0.5 ? 4 * p ** 3 : 1 - (2 - 2 * p) ** 3 / 2);

/** Calls draw with a progress from 0 to 1. Returns a function that jumps to the end. */
export function tween(duration, draw) {
  if (!motionOn() || duration <= 0) {
    draw(1);
    return () => {};
  }
  let frame = 0;
  const begin = performance.now();
  const tick = (now) => {
    const progress = Math.min(1, Math.max(0, (now - begin) / duration));
    draw(easeInOut(progress));
    if (progress < 1) {
      frame = requestAnimationFrame(tick);
    }
  };
  draw(0);
  frame = requestAnimationFrame(tick);
  return () => cancelAnimationFrame(frame);
}
