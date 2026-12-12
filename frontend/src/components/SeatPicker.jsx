import { useCallback, useEffect, useState } from 'react';
import { api } from '../api.js';
import { ARTIST_PROFILES } from '../artistProfiles.js';
import {
  MAX_SEATS, SECTION_NAMES, formatCount, formatINR, formatShowDate, groupBlocks, groupByRow,
  isValidEmail, seatLabel, toggleSeat, totalPrice,
} from '../utils.js';

export default function SeatPicker({ concertId, onBack, onDone }) {
  const [concert, setConcert] = useState(null);
  const [blocks, setBlocks] = useState([]);
  const [activeBlock, setActiveBlock] = useState(null);
  const [seats, setSeats] = useState([]);
  const [selected, setSelected] = useState([]);
  const [form, setForm] = useState({ name: '', email: '' });
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [booking, setBooking] = useState(null);

  const loadShow = useCallback(async () => {
    const [c, b] = await Promise.all([api.concert(concertId), api.blocks(concertId)]);
    setConcert(c);
    setBlocks(b);
    if (b.length === 1) setActiveBlock(b[0].blockName);   // small venue: go straight to the seats
  }, [concertId]);

  const loadSeats = useCallback(async () => {
    if (activeBlock) setSeats(await api.seats(concertId, activeBlock));
  }, [concertId, activeBlock]);

  useEffect(() => { loadShow().catch((e) => setError(e.message)); }, [loadShow]);
  useEffect(() => { loadSeats().catch((e) => setError(e.message)); }, [loadSeats]);

  const submit = async (e) => {
    e.preventDefault();
    if (!form.name.trim()) return setError('Enter the name for the booking.');
    if (!isValidEmail(form.email)) return setError('Enter a valid email. You’ll use it to find your tickets.');
    setError('');
    setSaving(true);
    try {
      setBooking(await api.book({
        concertId,
        customerName: form.name,
        email: form.email,
        seatIds: selected.map((s) => s.id),
      }));
    } catch (err) {
      if (err.status === 409) {          // someone got there first: refresh what is left
        setSelected([]);
        await Promise.all([loadShow(), loadSeats()]);
      }
      setError(err.message);
    } finally {
      setSaving(false);
    }
  };

  if (booking) return <Confirmation booking={booking} onDone={() => onDone(booking.email)} onBack={onBack} />;
  if (!concert) return <p className="muted page-pad">{error || 'Loading seats…'}</p>;

  const groups = groupBlocks(blocks);
  const bigVenue = blocks.length > 1;
  const date = formatShowDate(concert.showDate);
  const artistProfile = ARTIST_PROFILES.find((profile) => profile.name === concert.artist);
  const rows = groupByRow(seats);
  const isSelected = (id) => selected.some((s) => s.id === id);
  const selectBlock = (block) => {
    setActiveBlock(block);
    setSeats([]);
  };

  return (
    <div className="booking" data-artist={concert.artist}>
      <button className="text-link" onClick={onBack}>Back to tour dates</button>
      <header className="booking-head">
        <h1>{concert.city}</h1>
        <div className="booking-head-details">
          {artistProfile && <img className="booking-logo" src={artistProfile.logo} alt={`${concert.artist} logo`} />}
          <p>{concert.artist}, {concert.venue}, {date.full}</p>
        </div>
      </header>

      <div className="booking-grid">
        <section className="hall" aria-label="Seat map">
          <ul className="legend">
            {groups.map((g) => (
              <li key={g.section}><span className={`facet facet-${g.section}`} aria-hidden="true" />{SECTION_NAMES[g.section]}, {formatINR(g.price)}</li>
            ))}
            <li><span className="facet facet-taken" aria-hidden="true" />Taken</li>
          </ul>

          {bigVenue && (
            <div className="arena-planner">
              <p className="muted">
                {formatCount(concert.availableSeats)} seats left across {blocks.length} sections.
                Select a colored section on the arena map to view its seats.
              </p>
              <ArenaMap groups={groups} artist={concert.artist} logo={artistProfile?.logo} activeBlock={activeBlock} onSelect={selectBlock} />
              <p className="arena-map-note">The highlighted block matches the seat rows shown below.</p>
            </div>
          )}

          {activeBlock && (
            <>
              {bigVenue && (
                <div className="block-bar">
                  <button className="text-link" onClick={() => { setActiveBlock(null); setSeats([]); }}>Clear block</button>
                  <strong>Selected block {activeBlock}</strong>
                </div>
              )}
              <div className="rows">
                {rows.map((r) => (
                  <div className="row" key={r.row}>
                    <span className="row-label">{r.row}</span>
                    <div className="row-seats">
                      {r.seats.map((s) => {
                        const taken = s.status !== 'AVAILABLE';
                        const picked = isSelected(s.id);
                        return (
                          <button
                            key={s.id}
                            className="seat"
                            disabled={taken}
                            aria-pressed={picked}
                            aria-label={`${SECTION_NAMES[s.section]}, ${seatLabel(s)}, ${formatINR(s.price)}${taken ? ', taken' : ''}`}
                            onClick={() => setSelected((prev) => toggleSeat(prev, s))}
                          >
                            <span className={`facet${r.seats.length > 12 ? ' dense' : ''} facet-${taken ? 'taken' : s.section}${picked ? ' picked' : ''}`}>
                              {s.seatNumber}
                            </span>
                          </button>
                        );
                      })}
                    </div>
                    <span className="row-label">{r.row}</span>
                  </div>
                ))}
              </div>
            </>
          )}
        </section>

        <aside className="summary">
          <h2>Your seats</h2>
          {selected.length === 0 ? (
            <p className="muted">Tap up to {MAX_SEATS} seats on the map.</p>
          ) : (
            <ul className="picked-list">
              {selected.map((s) => (
                <li key={s.id}>
                  <span>{SECTION_NAMES[s.section]}, {seatLabel(s)}</span>
                  <span>{formatINR(s.price)}</span>
                </li>
              ))}
            </ul>
          )}
          {selected.length >= MAX_SEATS && <p className="muted small">That’s the limit of {MAX_SEATS} seats per booking.</p>}
          <p className="total"><span>Total</span><strong>{formatINR(totalPrice(selected))}</strong></p>

          <form onSubmit={submit} noValidate>
            <label>
              Name on booking
              <input value={form.name} autoComplete="name" onChange={(e) => setForm({ ...form, name: e.target.value })} />
            </label>
            <label>
              Email
              <input type="email" value={form.email} autoComplete="email" onChange={(e) => setForm({ ...form, email: e.target.value })} />
            </label>
            {error && <p className="notice" role="alert">{error}</p>}
            <button className="btn btn-wide" disabled={selected.length === 0 || saving}>
              {saving ? 'Booking…' : selected.length
                ? `Book ${selected.length} seat${selected.length > 1 ? 's' : ''}`
                : 'Select seats to book'}
            </button>
          </form>
        </aside>
      </div>
    </div>
  );
}

const ARENA_RINGS = {
  VIP: { innerX: 112, innerY: 78, outerX: 168, outerY: 124 },
  R: { innerX: 188, innerY: 138, outerX: 250, outerY: 184 },
  S: { innerX: 270, innerY: 198, outerX: 332, outerY: 244 },
};

function polarPoint(radiusX, radiusY, angle) {
  return {
    x: 400 + radiusX * Math.cos(angle),
    y: 300 + radiusY * Math.sin(angle),
  };
}

function blockWedge(ring, start, end) {
  const outerStart = polarPoint(ring.outerX, ring.outerY, start);
  const outerEnd = polarPoint(ring.outerX, ring.outerY, end);
  const innerEnd = polarPoint(ring.innerX, ring.innerY, end);
  const innerStart = polarPoint(ring.innerX, ring.innerY, start);
  const point = ({ x, y }) => `${x.toFixed(1)} ${y.toFixed(1)}`;

  return `M ${point(outerStart)} A ${ring.outerX} ${ring.outerY} 0 0 1 ${point(outerEnd)} L ${point(innerEnd)} A ${ring.innerX} ${ring.innerY} 0 0 0 ${point(innerStart)} Z`;
}

function ArenaMap({ groups, artist, logo, activeBlock, onSelect }) {
  return (
    <div className="arena-map-scroll">
      <svg className="arena-map" viewBox="0 0 800 600" role="group" aria-label="Interactive arena seating map">
        <ellipse className="arena-shell" cx="400" cy="300" rx="374" ry="274" />
        <ellipse className="arena-concourse" cx="400" cy="300" rx="345" ry="255" />
        <text className="arena-map-label" x="400" y="52" textAnchor="middle">UPPER BOWL</text>
        <text className="arena-map-label" x="400" y="112" textAnchor="middle">LOWER BOWL</text>

        {groups.map((group) => {
          const ring = ARENA_RINGS[group.section] || ARENA_RINGS.S;
          const step = (Math.PI * 2) / group.blocks.length;
          return group.blocks.map((block, index) => {
            const start = -Math.PI / 2 + index * step - step / 2;
            const end = start + step;
            const middle = start + step / 2;
            const labelPoint = polarPoint((ring.innerX + ring.outerX) / 2, (ring.innerY + ring.outerY) / 2, middle);
            const left = Number(block.available);
            const isFull = left === 0;
            const isActive = block.blockName === activeBlock;

            return (
              <g
                key={block.blockName}
                className={`arena-block${isActive ? ' active' : ''}${isFull ? ' full' : ''}`}
                role="button"
                tabIndex={isFull ? -1 : 0}
                aria-label={`Block ${block.blockName}, ${SECTION_NAMES[block.section]}, ${isFull ? 'full' : `${formatCount(left)} seats left`}`}
                aria-disabled={isFull}
                onClick={() => { if (!isFull) onSelect(block.blockName); }}
                onKeyDown={(event) => {
                  if (event.key === 'Enter' || event.key === ' ') {
                    event.preventDefault();
                    if (!isFull) onSelect(block.blockName);
                  }
                }}
              >
                <title>{`Block ${block.blockName}: ${isFull ? 'full' : `${formatCount(left)} seats left`}`}</title>
                <path d={blockWedge(ring, start, end)} className={`arena-block-shape section-${block.section}`} />
                <text
                  className="arena-block-label"
                  x={labelPoint.x}
                  y={labelPoint.y}
                  textAnchor="middle"
                  dominantBaseline="central"
                >
                  {block.blockName}
                </text>
              </g>
            );
          });
        })}

        <path className="arena-runway" d="M 386 283 L 386 185 Q 386 176 395 176 L 405 176 Q 414 176 414 185 L 414 283 Z" />
        <rect className="arena-main-stage" x="340" y="137" width="120" height="52" rx="19" />
        <text className="arena-stage-main-label" x="400" y="166" textAnchor="middle">MAIN STAGE</text>
        <circle className="arena-stage-glow" cx="400" cy="303" r="52" />
        <circle className="arena-stage-disc" cx="400" cy="303" r="43" />
        <text className="arena-stage-title" x="400" y="300" textAnchor="middle">{'ROUND STAGE'}</text>
        {logo && (
          <image
            className="arena-stage-logo"
            href={logo}
            x="365"
            y="307"
            width="70"
            height="32"
            preserveAspectRatio="xMidYMid meet"
            role="img"
            aria-label={`${artist} logo`}
          />
        )}
        <text className="arena-entrance" x="400" y="574" textAnchor="middle">ARENA ENTRANCE</text>
      </svg>
    </div>
  );
}

function Confirmation({ booking, onDone, onBack }) {
  const date = formatShowDate(booking.showDate);
  return (
    <section className="confirm">
      <p className="muted">Booking confirmed</p>
      <p className="reference">{booking.reference}</p>
      <p>Keep this reference. You’ll show it at the venue entrance.</p>
      <dl className="facts">
        <div><dt>Show</dt><dd>{booking.artist}, {booking.city}, {date.full}</dd></div>
        <div><dt>Seats</dt><dd>{booking.seats.join(', ')}</dd></div>
        <div><dt>Total</dt><dd>{formatINR(booking.totalAmount)}</dd></div>
        <div><dt>Email</dt><dd>{booking.email}</dd></div>
      </dl>
      <div className="actions">
        <button className="btn" onClick={onDone}>View my tickets</button>
        <button className="btn ghost" onClick={onBack}>Book another show</button>
      </div>
    </section>
  );
}
