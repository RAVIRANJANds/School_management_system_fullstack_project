import { Link } from 'react-router-dom';

function ErrorPage({ code, title, text }: { code: string; title: string; text: string }) {
  return (
    <div className="text-center py-5">
      <div className="display-3 fw-bold text-secondary">{code}</div>
      <h1 className="h4">{title}</h1>
      <p className="text-muted">{text}</p>
      <Link to="/" className="btn btn-primary">Go home</Link>
    </div>
  );
}

export const NotFoundPage = () => <ErrorPage code="404" title="Page not found" text="The page you requested does not exist." />;
export const ForbiddenPage = () => (
  <ErrorPage code="403" title="Access denied" text="Your role does not have permission to open this page." />
);
