import { get, ServerGone } from './api.js';
import { button, h } from './dom.js';
import { applyMotion } from './motion.js';
import { recall, remember } from './storage.js';
import { loadTexts, t } from './texts.js';
import { showTour } from './tour.js';
import * as ascii from './pages/ascii.js';
import * as avl from './pages/avl.js';
import * as benchmark from './pages/benchmark.js';
import * as complexity from './pages/complexity.js';
import * as glossary from './pages/glossary.js';
import * as graph from './pages/graph.js';
import * as heap from './pages/heap.js';
import * as home from './pages/home.js';
import * as quit from './pages/quit.js';
import * as search from './pages/search.js';
import * as sort from './pages/sort.js';

const PAGES = { ascii, benchmark, avl, heap, graph, search, sort, complexity, quit, glossary };
const MENU = ['ascii', 'benchmark', 'avl', 'heap', 'graph', 'search', 'sort', 'complexity', 'quit'];

const main = document.getElementById('main');
let meta = null;
let disposePage = () => {};
let choice = null; // passed from one page to the next, e.g. which algorithm to open

/** Opens a page. The choice does not go into the address, which holds only the page name. */
function open(page, nextChoice = null) {
  choice = nextChoice;
  if (location.hash === `#/${page}`) {
    render(true);
  } else {
    location.hash = `#/${page}`;
  }
}

function buildFrame() {
  document.title = t('ui.title');
  document.getElementById('skip-link').textContent = t('ui.skip');
  document.getElementById('skip-link').addEventListener('click', (event) => {
    event.preventDefault(); // the address is used for pages
    main.focus();
  });
  const theme = button('', () => {
    const dark = document.documentElement.dataset.theme !== 'dark';
    document.documentElement.dataset.theme = dark ? 'dark' : 'light';
    remember('theme', dark ? 'dark' : 'light');
    nameTheme();
  });
  const nameTheme = () => {
    theme.textContent = t(document.documentElement.dataset.theme === 'dark' ? 'ui.themeLight' : 'ui.themeDark');
  };
  nameTheme();
  matchMedia('(prefers-color-scheme: dark)').addEventListener('change', (event) => {
    if (!recall('theme')) {
      document.documentElement.dataset.theme = event.matches ? 'dark' : 'light';
      nameTheme();
    }
  });
  const link = (id, number) => h('li', {}, h('a', { href: `#/${id}`, 'data-page': id },
    number ? h('span', { class: 'nav-number' }, number) : null, h('span', {}, t(`menu.${id}`))));
  document.getElementById('sidebar').append(
    h('a', { class: 'brand', href: '#/' }, t('ui.title')),
    h('nav', { 'aria-label': t('ui.navigation') },
      h('ol', { class: 'nav-list' }, MENU.map((id, i) => link(id, i + 1))),
      h('ul', { class: 'nav-list nav-extra' }, link('glossary'))),
    h('div', { class: 'theme-switch' }, theme));
}

function render(moveFocus) {
  const id = location.hash.replace(/^#\/?/, '');
  const page = PAGES[id] ?? home;
  disposePage();
  main.replaceChildren();
  disposePage = page.render(main, { meta, open, choice, menu: MENU }) ?? (() => {});
  choice = null;
  document.querySelectorAll('[data-page]').forEach((link) => {
    if (link.dataset.page === id) {
      link.setAttribute('aria-current', 'page');
      if (link.closest('.sidebar').scrollWidth > innerWidth) {
        link.scrollIntoView({ block: 'nearest', inline: 'center' });
      }
    } else {
      link.removeAttribute('aria-current');
    }
  });
  const title = main.querySelector('h1');
  document.title = PAGES[id] ? `${title.textContent} – ${t('ui.title')}` : t('ui.title');
  if (moveFocus) {
    scrollTo(0, 0);
    main.focus();
  }
}

async function start() {
  await loadTexts('de');
  applyMotion();
  buildFrame();
  try {
    meta = await get('/api/meta');
  } catch (error) {
    if (error instanceof ServerGone) {
      return; // the banner explains what to do
    }
    throw error;
  }
  addEventListener('hashchange', () => render(true));
  render(false);
  if (!PAGES[location.hash.replace(/^#\/?/, '')]) {
    showTour(false);
  }
}

start();
