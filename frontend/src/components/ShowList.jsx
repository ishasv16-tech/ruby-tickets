import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { formatCount, formatShowDate } from '../utils.js';
import { ARTIST_PROFILES } from '../artistProfiles.js';

const HEADLINES = {
  All: ['Live', '2027'],
  Jennie: ['Jennie', 'Ruby'],
  BTS: ['BTS', 'Live'],
  BLACKPINK: ['Black', 'Pink'],
  KATSEYE: ['KAT', 'SEYE'],
  TXT: ['TXT', 'Live'],
  'Stray Kids': ['Stray', 'Kids'],
  aespa: ['aespa', 'Live'],
  ITZY: ['ITZY', 'Live'],
  CORTIS: ['CORTIS', 'Live'],
  NewJeans: ['New', 'Jeans'],
  BABYMONSTER: ['Baby', 'Monster'],
};

export default function ShowList({ onPick }) {
  const [concerts, setConcerts] = useState(null);
  const [error, setError] = useState('');
  const [artist, setArtist] = useState('All');
  const [selectedSong, setSelectedSong] = useState('');

  useEffect(() => {
    api.concerts().then(setConcerts).catch((e) => setError(e.message));
  }, []);

  const artists = ['All', ...ARTIST_PROFILES.map((profile) => profile.name)];
  const shown = (concerts ?? []).filter((c) => artist === 'All' || c.artist === artist);
  const profile = ARTIST_PROFILES.find((item) => item.name === artist);
  const artistStyle = profile ? {
    '--artist-color': profile.primary,
    '--artist-accent': profile.accent || profile.primary,
  } : undefined;
  const [first, second] = HEADLINES[artist] ?? [artist, 'Live'];

  return (
    <>
      <section className="hero" data-artist={artist} style={artistStyle}>
        <h1 className={profile ? 'hero-logo-heading' : 'wordmark'}>
          {profile ? (
            <img className="hero-logo" src={profile.logo} alt={`${profile.name} logo`} />
          ) : (
            <>
              <span>{first}</span>
              <span className="wordmark-second">{second}</span>
            </>
          )}
        </h1>
        <p className="hero-copy">Pick a show, choose up to four seats, and get your booking reference straight away.</p>
      </section>

      <section aria-labelledby="dates-heading">
        <h2 id="dates-heading" className="section-title">Tour dates</h2>

        {concerts && (
          <div className="filters" role="group" aria-label="Filter by artist" data-artist={artist} style={artistStyle}>
            {artists.map((a) => (
              <button key={a} className="chip" aria-pressed={a === artist} onClick={() => {
                setArtist(a);
                setSelectedSong('');
              }}>{a}</button>
            ))}
          </div>
        )}

        {error && <p className="notice" role="alert">Tour dates didn’t load: {error}. Check that the backend is running, then refresh.</p>}
        {!concerts && !error && <p className="muted">Loading tour dates…</p>}
        {concerts && shown.length === 0 && <p className="muted">No upcoming concerts are listed for {artist}.</p>}

        <ul className="show-list">
          {shown.map((c) => {
            const date = formatShowDate(c.showDate);
            const soldOut = c.availableSeats === 0;
            const showProfile = ARTIST_PROFILES.find((item) => item.name === c.artist);
            return (
              <li key={c.id} className="show" data-artist={c.artist}
                style={showProfile ? { '--artist-color': showProfile.primary } : undefined}>
                <div className="show-date">
                  <span className="show-day">{date.day}</span>
                  <span>{date.month}</span>
                </div>
                <div className="show-info">
                  <h3>{c.city}</h3>
                  <p className="show-artist">
                    {showProfile && <img className="show-artist-logo" src={showProfile.logo} alt="" />}
                    <span>{c.artist}, {c.venue}</span>
                  </p>
                  <p className="muted">{date.full}</p>
                </div>
                <div className="show-action">
                  <p className={soldOut ? 'seats-left sold' : 'seats-left'}>
                    {soldOut ? 'Sold out' : `${formatCount(c.availableSeats)} of ${formatCount(c.totalSeats)} seats left`}
                  </p>
                  <button className="btn" disabled={soldOut} onClick={() => onPick(c.id)}>Choose seats</button>
                </div>
              </li>
            );
          })}
        </ul>

        {profile && artist !== 'All' && (
          <section className="artist-profile" data-artist={artist} style={artistStyle} aria-labelledby="artist-profile-heading">
            <div className="artist-profile-header">
              <p className="artist-profile-kicker">POPULAR TRACKS</p>
              <h2 id="artist-profile-heading" className="artist-profile-logo-heading">
                <img className="artist-profile-logo" src={profile.logo} alt={`${profile.name} logo`} />
              </h2>
              <p className="muted">Track picks only; this is not a confirmed concert setlist. Select a song to check lyrics availability.</p>
            </div>
            <ol className="artist-track-list">
              {profile.songs.map((song, index) => (
                <li key={song}>
                  <button
                    type="button"
                    aria-expanded={selectedSong === song}
                    aria-controls="lyrics-info"
                    onClick={() => setSelectedSong((current) => current === song ? '' : song)}
                  >
                    <span className="track-index">{String(index + 1).padStart(2, '0')}</span>
                    <span>{song}</span>
                    <span className="track-lyrics-label">Select</span>
                  </button>
                </li>
              ))}
            </ol>
            {selectedSong && (
              <p id="lyrics-info" className="notice" role="status">
                Lyrics for {profile.name} — {selectedSong} can’t be displayed from Spotify; a licensed lyrics provider is required.
              </p>
            )}
          </section>
        )}
      </section>
    </>
  );
}
