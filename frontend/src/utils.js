export const MAX_SEATS = 4;

export const SECTION_NAMES = { VIP: 'VIP', R: 'R seats', S: 'S seats' };

export function groupByRow(seats) {
  const rows = new Map();
  for (const seat of seats) {
    if (!rows.has(seat.rowLabel)) rows.set(seat.rowLabel, []);
    rows.get(seat.rowLabel).push(seat);
  }
  return [...rows.entries()]
    .sort(([a], [b]) => a.localeCompare(b))
    .map(([row, list]) => ({
      row,
      section: list[0].section,
      seats: [...list].sort((a, b) => a.seatNumber - b.seatNumber),
    }));
}

export function totalPrice(seats) {
  return seats.reduce((sum, seat) => sum + Number(seat.price), 0);
}

export function sectionPrices(seats) {
  const prices = {};
  for (const seat of seats) prices[seat.section] ??= Number(seat.price);
  return prices;
}

/** Returns the new selection after a seat is tapped. */
export function toggleSeat(selected, seat, max = MAX_SEATS) {
  if (seat.status !== 'AVAILABLE') return selected;
  if (selected.some((s) => s.id === seat.id)) return selected.filter((s) => s.id !== seat.id);
  if (selected.length >= max) return selected;
  return [...selected, seat];
}

export function formatINR(amount) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 0,
  }).format(Number(amount));
}

export function formatShowDate(iso) {
  const d = new Date(iso);
  return {
    day: d.getDate(),
    month: d.toLocaleString('en-IN', { month: 'short' }),
    full: d.toLocaleString('en-IN', {
      weekday: 'short', day: 'numeric', month: 'long', year: 'numeric', hour: 'numeric', minute: '2-digit',
    }),
  };
}

export function isValidEmail(email) {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim());
}

/** Groups the block summary by section, keeping the order the API sent. */
export function groupBlocks(blocks) {
  const groups = [];
  for (const block of blocks) {
    let group = groups.find((g) => g.section === block.section);
    if (!group) {
      group = { section: block.section, price: Number(block.price), blocks: [] };
      groups.push(group);
    }
    group.blocks.push(block);
  }
  return groups;
}

export function seatLabel(seat) {
  const where = seat.blockName && seat.blockName !== 'MAIN' ? `block ${seat.blockName}, ` : '';
  return `${where}row ${seat.rowLabel} seat ${seat.seatNumber}`;
}

export const formatCount = (n) => new Intl.NumberFormat('en-IN').format(n);
