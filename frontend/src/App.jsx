import { Route, Routes } from 'react-router';
import SiteNav from './components/SiteNav.jsx';
import Landing from './pages/Landing.jsx';
import Cars from './pages/Cars.jsx';
import Book from './pages/Book.jsx';
import Return from './pages/Return.jsx';
import Admin from './pages/Admin.jsx';
import NotFound from './pages/NotFound.jsx';

export default function App() {
  return (
    <>
      <a className="skip" href="#main">Skip to content</a>
      <SiteNav />
      <Routes>
        <Route path="/" element={<Landing />} />
        <Route path="/cars" element={<Cars />} />
        <Route path="/book" element={<Book />} />
        <Route path="/return" element={<Return />} />
        <Route path="/admin" element={<Admin />} />
        <Route path="*" element={<NotFound />} />
      </Routes>
    </>
  );
}
