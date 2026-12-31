import type { Role } from '../types/api';

export interface NavItem {
  to: string;
  label: string;
  icon: string;
  roles: Role[];
}

/** One list drives both the sidebar and what each role can see. */
export const NAV_ITEMS: NavItem[] = [
  { to: '/dashboard', label: 'Dashboard', icon: '📊', roles: ['ADMIN', 'TEACHER', 'LIBRARIAN', 'TRANSPORT_MANAGER'] },
  { to: '/portal', label: 'My Portal', icon: '🎒', roles: ['STUDENT'] },
  { to: '/students', label: 'Students', icon: '🧑‍🎓', roles: ['ADMIN', 'TEACHER', 'LIBRARIAN', 'TRANSPORT_MANAGER'] },
  { to: '/teachers', label: 'Teachers', icon: '👩‍🏫', roles: ['ADMIN', 'TEACHER'] },
  { to: '/classes', label: 'Classes & Subjects', icon: '🏫', roles: ['ADMIN', 'TEACHER'] },
  { to: '/attendance', label: 'Attendance', icon: '✅', roles: ['ADMIN', 'TEACHER'] },
  { to: '/library', label: 'Library', icon: '📚', roles: ['ADMIN', 'LIBRARIAN', 'TEACHER', 'STUDENT'] },
  { to: '/transport', label: 'Transport', icon: '🚌', roles: ['ADMIN', 'TRANSPORT_MANAGER'] },
  { to: '/fees', label: 'Fees', icon: '💰', roles: ['ADMIN'] },
  { to: '/notifications', label: 'Notifications', icon: '🔔', roles: ['ADMIN', 'TEACHER', 'LIBRARIAN', 'TRANSPORT_MANAGER', 'STUDENT'] },
  { to: '/audit-logs', label: 'Audit Log', icon: '🧾', roles: ['ADMIN'] },
  { to: '/users', label: 'Users', icon: '🔐', roles: ['ADMIN'] },
];
