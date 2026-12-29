import { Link } from 'react-router';
import Page from '../components/Page.jsx';

export default function NotFound() {
  return (
    <Page title="Wrong turn" intro="That page doesn’t exist.">
      <Link className="button" to="/cars">See the cars</Link>
    </Page>
  );
}
