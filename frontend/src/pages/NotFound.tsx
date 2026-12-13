import { EmptyState } from '../components/ui';
import { useTitle } from '../hooks';
import { Link } from '../router';

export function NotFound() {
  useTitle('Not found');
  return (
    <EmptyState title="Page not found">
      That page does not exist. <Link to="/tracks">Browse Tracks</Link>
    </EmptyState>
  );
}
