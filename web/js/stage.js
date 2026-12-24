import { copyButton } from './controls.js';
import { button, h } from './dom.js';
import { motionOn } from './motion.js';
import { createPlayer } from './player.js';
import { recall, remember } from './storage.js';
import { t } from './texts.js';

const VIEWS = ['drawing', 'ascii', 'both'];

/** Everything that belongs to one run: drawing, explanation, counters, pseudocode, ASCII and theory. */
function createPanel(view, { steps, info }, open) {
  const explanation = h('p', { class: 'explanation', 'aria-live': 'polite' });
  const values = {};
  const counters = h('dl', { class: 'counters' }, Object.keys(steps[0].counters).sort().map((name) => {
    values[name] = h('dd', {});
    return h('div', {}, h('dt', {}, t(`counter.${name}`)), values[name]);
  }));
  const code = h('ol', { class: 'code', tabindex: 0, 'aria-label': t('ui.code') },
    info.code.map((line) => h('li', {}, line)));
  const ascii = h('pre', { class: 'ascii', tabindex: 0, 'aria-label': t('ui.ascii') });
  const theory = h('dl', { class: 'theory' }, [
    ['idea', info.idea], ['picture', info.picture], ['invariant', info.invariant],
    ['requirement', info.requirement], ['best', info.best], ['average', info.average],
    ['worst', info.worst], ['space', info.space],
    ...(info.stable === undefined ? [] : [['stable', t(info.stable ? 'ui.yes' : 'ui.no')]]),
  ].flatMap(([name, text]) => [h('dt', {}, t(`theory.${name}`)), h('dd', {}, text)]));
  return {
    visual: h('div', { class: 'visual' }, view.element, view.legend ?? null),
    asciiBox: h('div', { class: 'ascii-box' }, ascii, copyButton(t('ui.copyDiagram'), () => ascii.textContent)),
    narration: h('div', { class: 'narration' }, explanation, counters),
    extra: view.extra ?? null,
    details: h('div', { class: 'details-group' },
      h('details', { open: open[0] }, h('summary', {}, t('ui.code')), code),
      h('details', { open: open[1] }, h('summary', {}, t('ui.theory')), theory)),
    show(index, duration, forward) {
      const position = Math.min(index, steps.length - 1); // the shorter run waits on its last step
      const step = steps[position];
      view.show(step, index === position ? duration : 0, steps[position - 1], forward, steps[position + 1]);
      if (explanation.textContent !== step.explanation) {
        explanation.textContent = step.explanation;
      }
      Object.entries(step.counters).forEach(([name, value]) => { values[name].textContent = value; });
      [...code.children].forEach((line, i) => line.setAttribute('aria-current', String(i === step.code_line)));
      ascii.textContent = step.ascii;
    },
  };
}

/** One or two runs with a single step player. */
export function createStage(onStep = () => {}, drawingName = t('ui.view.drawing')) {
  let panels = [];
  let open = [true, false]; // opened sections stay open for the next run
  const player = createPlayer((index, duration, forward) => {
    panels.forEach((panel) => panel.show(index, duration, forward));
    onStep(index);
  });
  const content = h('div', { class: 'stage' });
  let mode = VIEWS.includes(recall('view')) ? recall('view') : 'both';
  const switches = VIEWS.map((name) => button(name === 'drawing' ? drawingName : t(`ui.view.${name}`), () => {
    mode = name;
    remember('view', name);
    showMode();
  }));
  const viewSwitch = h('div', { class: 'button-row view-switch', role: 'group', 'aria-label': t('ui.view.name') },
    h('span', {}, t('ui.view.name')), switches);
  const showMode = () => {
    content.dataset.view = mode;
    switches.forEach((entry, i) => entry.setAttribute('aria-pressed', String(VIEWS[i] === mode)));
  };
  showMode();
  const element = h('div', {}, viewSwitch, content);
  const rememberOpen = () => {
    const details = [...element.querySelectorAll('details')].slice(0, open.length);
    if (details.length > 0) {
      open = details.map((entry) => entry.open);
    }
  };

  return {
    element,
    /** @param runs list of {view, steps, info} */
    load(runs, autoplay = true) {
      rememberOpen();
      panels = runs.map((run) => createPanel(run.view, run, open));
      content.className = runs.length > 1 ? 'stage compare' : 'stage';
      if (runs.length > 1) {
        content.replaceChildren(player.element, ...panels.map((panel, i) => h('section', { class: 'compare-column' },
          h('h2', {}, runs[i].info.name),
          ...[panel.visual, panel.narration, panel.asciiBox, panel.extra, panel.details].filter(Boolean))));
      } else {
        const [panel] = panels;
        content.replaceChildren(...[panel.visual, player.element, panel.narration, panel.asciiBox, panel.extra, panel.details]
          .filter(Boolean));
      }
      viewSwitch.hidden = false;
      player.load(Math.max(...runs.map((run) => run.steps.length)), autoplay);
      if (autoplay && player.element.getBoundingClientRect().bottom > innerHeight) {
        element.scrollIntoView({ block: 'start', behavior: motionOn() ? 'smooth' : 'auto' }); // what moves must be visible
      }
    },
    /** Shows a hint or a still picture instead of a run. */
    clear(still) {
      rememberOpen();
      panels = [];
      player.load(1, false);
      const shown = typeof still === 'string' ? h('p', { class: 'empty' }, still) : still;
      content.className = 'stage';
      content.replaceChildren(shown);
      viewSwitch.hidden = true;
    },
    goTo: player.goTo,
    toEnd: () => player.goTo(Infinity),
    pause: player.pause,
    dispose: player.dispose,
  };
}
