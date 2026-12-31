import { useState } from 'react';
import { Button, Container, Dropdown, Nav, Navbar, Offcanvas } from 'react-bootstrap';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../hooks/useAuth';
import { NAV_ITEMS } from '../routes/navigation';
import { roleLabel } from '../utils/roles';
import logo from '../assets/logo.svg';

function SideNav({ onNavigate }: { onNavigate?: () => void }) {
  const { hasAnyRole } = useAuth();
  return (
    <Nav className="flex-column gap-1">
      {NAV_ITEMS.filter((item) => hasAnyRole(...item.roles)).map((item) => (
        <Nav.Link as={NavLink} key={item.to} to={item.to} onClick={onNavigate} className="sidebar-link">
          <span className="me-2" aria-hidden>{item.icon}</span>
          {item.label}
        </Nav.Link>
      ))}
    </Nav>
  );
}

export function MainLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [showMenu, setShowMenu] = useState(false);

  const handleLogout = async () => {
    await logout();
    navigate('/login', { replace: true });
  };

  return (
    <div className="d-flex min-vh-100">
      <aside className="sidebar d-none d-lg-flex flex-column p-3">
        <div className="d-flex align-items-center gap-2 mb-4 px-2">
          <img src={logo} width={32} height={32} alt="" />
          <span className="fw-semibold text-white">School MS</span>
        </div>
        <SideNav />
      </aside>

      <div className="flex-grow-1 d-flex flex-column bg-light">
        <Navbar bg="white" className="border-bottom px-3">
          <Button variant="outline-secondary" size="sm" className="d-lg-none me-2" onClick={() => setShowMenu(true)}>
            ☰
          </Button>
          <Navbar.Brand className="d-lg-none">School MS</Navbar.Brand>
          <div className="ms-auto">
            <Dropdown align="end">
              <Dropdown.Toggle variant="light" size="sm">
                {user?.displayName} <small className="text-muted">({user?.roles.map((r) => roleLabel[r]).join(', ')})</small>
              </Dropdown.Toggle>
              <Dropdown.Menu>
                <Dropdown.Item onClick={() => navigate('/profile')}>My profile</Dropdown.Item>
                <Dropdown.Divider />
                <Dropdown.Item onClick={handleLogout}>Log out</Dropdown.Item>
              </Dropdown.Menu>
            </Dropdown>
          </div>
        </Navbar>

        <Offcanvas show={showMenu} onHide={() => setShowMenu(false)} className="sidebar">
          <Offcanvas.Header closeButton closeVariant="white">
            <Offcanvas.Title className="text-white">School MS</Offcanvas.Title>
          </Offcanvas.Header>
          <Offcanvas.Body>
            <SideNav onNavigate={() => setShowMenu(false)} />
          </Offcanvas.Body>
        </Offcanvas>

        <main className="flex-grow-1 py-4">
          <Container fluid="xl">
            <Outlet />
          </Container>
        </main>
      </div>
    </div>
  );
}
