import { checkbox } from './controls.js';
import { button, h } from './dom.js';
import { motionForcedOff, motionOn, setMotion } from './motion.js';
import { t } from './texts.js';

const STEP_TIME = 600;
const ANIMATION_TIME = 420; // always shorter than a step, so a movement ends before the next one
const SPEEDS = [0.25, 0.5, 1, 1.5, 2, 4];
const TYPING = 'input, select, textarea';
const USES_SPACE = 'button, a, summary, [role="button"]';

/** Plays a list of steps. It only knows how many there are, showing them is the job of onShow. */
export function createPlayer(onShow) {
  let total = 0;
  let index = 0;
  let timer = null;

  const play = button('', () => (timer ? pause() : start()), 'primary');
  const first = button(t('ui.player.first'), () => jump(0));
  const previous = button(t('ui.player.previous'), () => jump(index - 1));
  const next = button(t('ui.player.next'), () => jump(index + 1));
  const last = button(t('ui.player.last'), () => jump(total - 1));
  const speed = h('select', {}, SPEEDS.map((value) => h('option', { value }, `${String(value).replace('.', ',')}x`)));
  speed.value = '1';
  const slider = h('input', { type: 'range', min: 1, max: 1, 'aria-label': t('ui.player.timeline') });
  const label = h('span', { class: 'step-label' });
  const motion = checkbox(t('ui.player.animations'), motionOn(), () => setMotion(motion.input.checked));
  motion.input.disabled = motionForcedOff();
  slider.addEventListener('input', () => jump(Number(slider.value) - 1));
  speed.addEventListener('change', () => {
    if (timer) {
      schedule();
    }
  });

  const element = h('div', { class: 'player', role: 'group', 'aria-label': t('ui.player.name') },
    h('div', { class: 'button-row' }, play, previous, next, first, last,
      h('label', {}, t('ui.player.speed'), speed), motion.element),
    h('div', { class: 'button-row' }, label), slider);

  function show(duration, forward = true) {
    slider.value = String(index + 1);
    label.textContent = t('ui.player.step', index + 1, total);
    slider.setAttribute('aria-valuetext', label.textContent);
    for (const [control, off] of [[first, index === 0], [previous, index === 0],
      [next, index === total - 1], [last, index === total - 1]]) {
      control.setAttribute('aria-disabled', String(off)); // stays focusable, unlike disabled
    }
    onShow(index, duration / Number(speed.value), forward);
  }

  function jump(target) {
    pause();
    move(target, Math.abs(target - index) === 1 ? ANIMATION_TIME : 0);
  }

  function move(target, duration) {
    const valid = Math.min(total - 1, Math.max(0, target));
    if (valid !== index) {
      const forward = valid > index;
      index = valid;
      show(duration, forward);
    }
  }

  function schedule() {
    clearInterval(timer);
    timer = setInterval(() => {
      move(index + 1, ANIMATION_TIME);
      if (index === total - 1) {
        pause();
      }
    }, STEP_TIME / Number(speed.value));
  }

  function start() {
    if (total < 2) {
      return;
    }
    if (index === total - 1) {
      move(0, 0);
    }
    schedule();
    play.textContent = t('ui.player.pause');
  }

  function pause() {
    clearInterval(timer);
    timer = null;
    play.textContent = t('ui.player.play');
  }

  function onKey(event) {
    if (total === 0 || event.ctrlKey || event.altKey || event.metaKey || event.defaultPrevented
      || document.querySelector('dialog[open]') || event.target.closest?.(TYPING)) {
      return;
    }
    const actions = {
      ArrowLeft: () => jump(index - 1),
      ArrowRight: () => jump(index + 1),
      Home: () => jump(0),
      End: () => jump(total - 1),
    };
    if (!event.target.closest?.(USES_SPACE)) {
      actions[' '] = () => (timer ? pause() : start());
    }
    if (actions[event.key]) {
      event.preventDefault();
      actions[event.key]();
    }
  }
  document.addEventListener('keydown', onKey);
  pause();

  return {
    element,
    load(count, autoplay) {
      pause();
      total = count;
      index = 0;
      slider.max = String(count);
      show(0);
      if (autoplay) {
        start();
      }
    },
    goTo: jump,
    pause,
    dispose() {
      pause();
      document.removeEventListener('keydown', onKey);
    },
  };
}
