import { describe, expect, it } from 'vitest';
import { MAX_SEATS, formatCount, formatINR, groupBlocks, groupByRow, isValidEmail, sectionPrices, seatLabel, toggleSeat, totalPrice } from './utils.js';

const seat = (id, row, number, status = 'AVAILABLE', price = 4500, section = 'S') =>
  ({ id, rowLabel: row, seatNumber: number, status, price, section });

describe('groupByRow', () => {
  it('orders rows alphabetically and seats by number', () => {
    const rows = groupByRow([seat(3, 'B', 2), seat(1, 'A', 2), seat(2, 'A', 1)]);
    expect(rows.map((r) => r.row)).toEqual(['A', 'B']);
    expect(rows[0].seats.map((s) => s.seatNumber)).toEqual([1, 2]);
  });
});

describe('totalPrice', () => {
  it('adds prices sent as strings or numbers', () => {
    expect(totalPrice([seat(1, 'A', 1, 'AVAILABLE', '12000.00'), seat(2, 'F', 1, 'AVAILABLE', 4500)])).toBe(16500);
  });
  it('is zero for no seats', () => {
    expect(totalPrice([])).toBe(0);
  });
});

describe('sectionPrices', () => {
  it('maps each section to its price', () => {
    expect(sectionPrices([seat(1, 'A', 1, 'AVAILABLE', 12000, 'VIP'), seat(2, 'F', 1)])).toEqual({ VIP: 12000, S: 4500 });
  });
});

describe('toggleSeat', () => {
  it('adds a free seat and removes it on a second tap', () => {
    const s = seat(1, 'A', 1);
    const once = toggleSeat([], s);
    expect(once).toEqual([s]);
    expect(toggleSeat(once, s)).toEqual([]);
  });
  it('ignores seats that are already booked', () => {
    expect(toggleSeat([], seat(1, 'A', 1, 'BOOKED'))).toEqual([]);
  });
  it(`stops at ${MAX_SEATS} seats`, () => {
    const full = [1, 2, 3, 4].map((n) => seat(n, 'A', n));
    expect(toggleSeat(full, seat(5, 'A', 5))).toHaveLength(MAX_SEATS);
  });
});

describe('formatINR', () => {
  it('uses Indian digit grouping', () => {
    expect(formatINR(120000)).toContain('1,20,000');
  });
});

describe('isValidEmail', () => {
  it('accepts normal addresses and rejects broken ones', () => {
    expect(isValidEmail('fan@example.com')).toBe(true);
    expect(isValidEmail(' fan@example.com ')).toBe(true);
    expect(isValidEmail('fan@')).toBe(false);
    expect(isValidEmail('')).toBe(false);
  });
});

describe('groupBlocks', () => {
  it('groups blocks by section in the order received', () => {
    const blocks = [
      { blockName: 'F1', section: 'VIP', price: 15000 },
      { blockName: 'F2', section: 'VIP', price: 15000 },
      { blockName: 'L1', section: 'R', price: 8000 },
    ];
    const groups = groupBlocks(blocks);
    expect(groups.map((g) => g.section)).toEqual(['VIP', 'R']);
    expect(groups[0].blocks).toHaveLength(2);
    expect(groups[1].price).toBe(8000);
  });
});

describe('seatLabel', () => {
  it('names the block only for stadium seats', () => {
    expect(seatLabel({ blockName: 'U12', rowLabel: 'C', seatNumber: 9 })).toBe('block U12, row C seat 9');
    expect(seatLabel({ blockName: 'MAIN', rowLabel: 'A', seatNumber: 1 })).toBe('row A seat 1');
  });
});

describe('formatCount', () => {
  it('groups digits the Indian way', () => {
    expect(formatCount(50000)).toBe('50,000');
    expect(formatCount(120000)).toBe('1,20,000');
  });
});
