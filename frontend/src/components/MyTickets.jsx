import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { formatINR, formatShowDate, isValidEmail } from '../utils.js';

export default function MyTickets({ initialEmail = '' }) {
  const [email, setEmail] = useState(initialEmail);
  const [bookings, setBookings] = useState(null);
  const [error, setError] = useState('');
  const [confirming, setConfirming] = useState(null);

  const search = async (address = email) => {
    if (!isValidEmail(address)) {
      setError('Enter the email you used when booking.');
      return;
    }
    setError('');
    try {
      setBookings(await api.bookingsFor(address));
    } catch (e) {
      setError(e.message);
    }
  };

  useEffect(() => {
    if (initialEmail) search(initialEmail);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [initialEmail]);

  const cancel = async (reference) => {
    try {
      await api.cancel(reference);
      setConfirming(null);
      await search();
    } catch (e) {
      setError(e.message);
    }
  };

  return (
    <section className="tickets">
      <h1>My tickets</h1>
      <form className="lookup" onSubmit={(e) => { e.preventDefault(); search(); }} noValidate>
        <label>
          Email used for booking
          <input type="email" value={email} autoComplete="email" onChange={(e) => setEmail(e.target.value)} />
        </label>
        <button className="btn">Find tickets</button>
      </form>

      {error && <p className="notice" role="alert">{error}</p>}
      {bookings?.length === 0 && <p className="muted">No bookings for this email yet. Pick a show from the tour dates to book one.</p>}

      <ul className="ticket-list">
        {bookings?.map((b) => {
          const date = formatShowDate(b.showDate);
          const cancelled = b.status === 'CANCELLED';
          return (
            <li key={b.reference} className={cancelled ? 'ticket cancelled' : 'ticket'}>
              <div>
                <p className="ticket-ref">{b.reference}</p>
                <h2>{b.city}</h2>
                <p>{b.artist}, {b.venue}, {date.full}</p>
                <p className="muted">{cancelled ? 'Cancelled. These seats went back on sale.' : b.seats.join(', ')}</p>
              </div>
              <div className="ticket-side">
                <strong>{formatINR(b.totalAmount)}</strong>
                {!cancelled && (confirming === b.reference ? (
                  <>
                    <button className="btn danger" onClick={() => cancel(b.reference)}>Yes, cancel booking</button>
                    <button className="btn ghost" onClick={() => setConfirming(null)}>Keep booking</button>
                  </>
                ) : (
                  <button className="btn ghost" onClick={() => setConfirming(b.reference)}>Cancel booking</button>
                ))}
              </div>
            </li>
          );
        })}
      </ul>
    </section>
  );
}
