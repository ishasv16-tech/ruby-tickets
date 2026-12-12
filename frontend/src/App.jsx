import { useState } from 'react';
import ShowList from './components/ShowList.jsx';
import SeatPicker from './components/SeatPicker.jsx';
import MyTickets from './components/MyTickets.jsx';

export default function App() {
  const [view, setView] = useState({ name: 'shows' });

  const go = (name, extra = {}) => {
    setView({ name, ...extra });
    window.scrollTo({ top: 0 });
  };

  return (
    <div className="app">
      <header className="topbar">
        <button className="brand" onClick={() => go('shows')}>Live tickets</button>
        <nav>
          <button className={view.name !== 'tickets' ? 'nav-link active' : 'nav-link'} onClick={() => go('shows')}>
            Shows
          </button>
          <button className={view.name === 'tickets' ? 'nav-link active' : 'nav-link'} onClick={() => go('tickets')}>
            My tickets
          </button>
        </nav>
      </header>

      <main>
        {view.name === 'shows' && <ShowList onPick={(concertId) => go('book', { concertId })} />}
        {view.name === 'book' && (
          <SeatPicker
            concertId={view.concertId}
            onBack={() => go('shows')}
            onDone={(email) => go('tickets', { email })}
          />
        )}
        {view.name === 'tickets' && <MyTickets initialEmail={view.email} />}
      </main>

      <footer className="footer">Student project. Show dates, venues and prices are sample data.</footer>
    </div>
  );
}
