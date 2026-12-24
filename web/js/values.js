import { field, InputError, numberInput, randomInt, readNumber, readNumbers, select, textInput } from './controls.js';
import { button, h } from './dom.js';
import { t } from './texts.js';

const KINDS = ['random', 'nearly', 'reversed', 'equal', 'negative'];
const MAX_SEED = 99999;

/** Small random generator with a seed, so the same numbers can be created again. */
function generator(seed) {
  let state = seed >>> 0;
  return () => {
    state = (state + 0x6D2B79F5) >>> 0;
    let mixed = Math.imul(state ^ (state >>> 15), state | 1);
    mixed ^= mixed + Math.imul(mixed ^ (mixed >>> 7), mixed | 61);
    return ((mixed ^ (mixed >>> 14)) >>> 0) / 4294967296;
  };
}

export const ascending = (values) => [...values].sort((a, b) => a - b);
export const isSorted = (values) => values.every((value, i) => i === 0 || values[i - 1] <= value);

export function createNumbers(kind, count, seed) {
  const random = generator(seed);
  const between = (min, max) => min + Math.floor(random() * (max - min + 1));
  if (kind === 'equal') {
    const few = [between(5, 35), between(36, 65), between(66, 99)];
    return Array.from({ length: count }, () => few[between(0, 2)]);
  }
  const numbers = Array.from({ length: count }, () => (kind === 'negative' ? between(-60, 60) : between(1, 99)));
  if (kind === 'negative' && numbers.every((value) => value >= 0)) {
    numbers[0] = -between(1, 60);
  }
  if (kind === 'reversed') {
    return ascending(numbers).reverse();
  }
  if (kind === 'nearly') {
    const sorted = ascending(numbers);
    for (let i = 0; i < Math.max(1, Math.floor(count / 8)); i += 1) {
      const place = between(0, count - 2);
      [sorted[place], sorted[place + 1]] = [sorted[place + 1], sorted[place]];
    }
    return sorted;
  }
  return numbers;
}

/**
 * Input for numbers with random values, presets and a visible seed.
 * onChange runs after every valid change, with {random: true} if the numbers were generated.
 */
export function createValueInput(limits, example, onChange) {
  const array = field({ label: t('ui.search.values'), term: 'array', wide: true, input: textInput(example),
    hint: t('ui.search.valuesHint', limits.array_size, limits.value_min, limits.value_max) });
  const kind = field({ label: t('ui.values.kind'), input: select(KINDS.map((id) => ({ value: id, label: t(`values.${id}`) }))) });
  const size = field({ label: '', input: h('input', { type: 'range', min: limits.array_size_min, max: limits.array_size, value: 12 }) });
  const seed = field({ label: t('ui.values.seed'), term: 'seed', input: numberInput(randomInt(1, MAX_SEED), 0, 2147483647),
    hint: t('ui.values.seedHint') });
  const showSize = () => {
    size.element.querySelector('label').textContent = t('ui.search.sizeValue', size.input.value);
  };
  showSize();

  function read() {
    const numbers = readNumbers(array.input.value, 'array');
    if (numbers.length < limits.array_size_min || numbers.length > limits.array_size
      || numbers.some((value) => value < limits.value_min || value > limits.value_max)) {
      throw new InputError('array', t('error.array', limits.array_size_min, limits.array_size, limits.value_min, limits.value_max));
    }
    return numbers;
  }

  function generate(newSeed) {
    if (newSeed) {
      seed.input.value = randomInt(1, MAX_SEED);
    }
    onChange({ random: () => {
      const numbers = createNumbers(kind.input.value, Number(size.input.value), readNumber(seed.input.value, 'seed'));
      array.input.value = numbers.join(', ');
      return numbers;
    } });
  }

  let timer = null;
  array.input.addEventListener('input', () => {
    clearTimeout(timer);
    timer = setTimeout(() => onChange({}), 350);
  });
  size.input.addEventListener('input', () => {
    showSize();
    generate(false);
  });
  kind.input.addEventListener('change', () => generate(false));
  seed.input.addEventListener('change', () => generate(false));

  return {
    fields: { array, seed },
    elements: [array.element, kind.element, size.element, seed.element],
    button: button(t('ui.values.new'), () => generate(true)),
    read,
    write(numbers) {
      clearTimeout(timer);
      array.input.value = numbers.join(', ');
    },
    dispose: () => clearTimeout(timer),
  };
}
