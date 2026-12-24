import { copyButton } from './controls.js';
import { h } from './dom.js';
import { createPlayer } from './player.js';
import { t } from './texts.js';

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
  ].flatMap(([name, text]) => [h('dt', {}, t(`theory.${name}`)), h('dd', {}, text)]));
  return {
    visual: h('div', { class: 'visual' }, view.element),
    narration: h('div', { class: 'narration' }, explanation, counters),
    extra: view.extra ?? null,
    details: h('div', { class: 'details-group' },
      h('details', { open: open[0] }, h('summary', {}, t('ui.code')), code),
      h('details', { open: open[1] }, h('summary', {}, t('ui.ascii')), ascii,
        copyButton(t('ui.copyDiagram'), () => ascii.textContent)),
      h('details', { open: open[2] }, h('summary', {}, t('ui.theory')), theory)),
    show(index, duration) {
      const position = Math.min(index, steps.length - 1); // the shorter run waits on its last step
      const step = steps[position];
      view.show(step, duration, steps[position - 1]);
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
export function createStage(onStep = () => {}) {
  let panels = [];
  let open = [true, false, false]; // opened sections stay open for the next run
  const player = createPlayer((index, duration) => {
    panels.forEach((panel) => panel.show(index, duration));
    onStep(index);
  });
  const element = h('div', { class: 'stage' });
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
      element.className = runs.length > 1 ? 'stage compare' : 'stage';
      if (runs.length > 1) {
        element.replaceChildren(player.element, ...panels.map((panel, i) => h('section', { class: 'compare-column' },
          h('h2', {}, runs[i].info.name),
          ...[panel.visual, panel.narration, panel.extra, panel.details].filter(Boolean))));
      } else {
        const [panel] = panels;
        element.replaceChildren(...[panel.visual, player.element, panel.narration, panel.extra, panel.details]
          .filter(Boolean));
      }
      player.load(Math.max(...runs.map((run) => run.steps.length)), autoplay);
    },
    /** Shows a hint or a still picture instead of a run. */
    clear(content) {
      rememberOpen();
      panels = [];
      player.load(1, false);
      const shown = typeof content === 'string' ? h('p', { class: 'empty' }, content) : content;
      element.className = 'stage';
      element.replaceChildren(shown);
    },
    goTo: player.goTo,
    dispose: player.dispose,
  };
}
