import type { Role } from './api';

// ---------------- auth ----------------
export interface UserInfo {
  id: number;
  username: string;
  email: string;
  roles: Role[];
  studentId: number | null;
  teacherId: number | null;
  displayName: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  user: UserInfo;
}

export interface UserAccount {
  id: number;
  username: string;
  email: string;
  enabled: boolean;
  roles: Role[];
  createdAt: string;
}

// ---------------- students & teachers ----------------
export type Gender = 'MALE' | 'FEMALE' | 'OTHER';
export type StudentStatus = 'ACTIVE' | 'INACTIVE' | 'GRADUATED' | 'TRANSFERRED';
export type EmploymentStatus = 'ACTIVE' | 'ON_LEAVE' | 'RESIGNED';

export interface Student {
  id: number;
  admissionNumber: string;
  rollNumber: number;
  firstName: string;
  lastName: string;
  fullName: string;
  dateOfBirth: string;
  gender: Gender;
  email: string | null;
  phone: string | null;
  address: string | null;
  guardianName: string;
  guardianPhone: string;
  admissionDate: string;
  sectionId: number;
  sectionName: string;
  classId: number;
  className: string;
  status: StudentStatus;
  userId: number | null;
  username: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface Teacher {
  id: number;
  employeeCode: string;
  firstName: string;
  lastName: string;
  fullName: string;
  email: string;
  phone: string | null;
  gender: Gender | null;
  qualification: string | null;
  specialization: string | null;
  joiningDate: string | null;
  status: EmploymentStatus;
  userId: number | null;
  username: string | null;
}

// ---------------- classes ----------------
export interface Subject {
  id: number;
  code: string;
  name: string;
  description: string | null;
}

export interface Section {
  id: number;
  name: string;
  capacity: number;
  roomNumber: string | null;
  classId: number;
  className: string;
  classTeacherId: number | null;
  classTeacherName: string | null;
}

export interface SchoolClass {
  id: number;
  name: string;
  gradeLevel: number;
  academicYear: string;
  description: string | null;
  sections: Section[];
  subjects: Subject[];
}

export interface TeachingAssignment {
  id: number;
  teacherId: number;
  teacherName: string;
  sectionId: number;
  sectionName: string;
  classId: number;
  className: string;
  subjectId: number;
  subjectCode: string;
  subjectName: string;
}

export type DayOfWeek = 'MONDAY' | 'TUESDAY' | 'WEDNESDAY' | 'THURSDAY' | 'FRIDAY' | 'SATURDAY' | 'SUNDAY';

export interface TimetableSlot {
  id: number;
  assignmentId: number;
  dayOfWeek: DayOfWeek;
  startTime: string;
  endTime: string;
  teacherId: number;
  teacherName: string;
  subjectId: number;
  subjectName: string;
  sectionId: number;
  sectionName: string;
  className: string;
}

// ---------------- library ----------------
export interface BookCategory {
  id: number;
  name: string;
  description: string | null;
}

export interface Book {
  id: number;
  isbn: string;
  title: string;
  author: string;
  publisher: string | null;
  publishedYear: number | null;
  categoryId: number | null;
  categoryName: string | null;
  totalCopies: number;
  availableCopies: number;
  shelfLocation: string | null;
}

export interface BookIssue {
  id: number;
  bookId: number;
  bookTitle: string;
  isbn: string;
  studentId: number;
  studentName: string;
  admissionNumber: string;
  issueDate: string;
  dueDate: string;
  returnDate: string | null;
  status: 'ISSUED' | 'RETURNED';
  fineAmount: number;
  overdue: boolean;
  daysOverdue: number;
  issuedBy: string;
  returnedTo: string | null;
}

// ---------------- transport ----------------
export type BusStatus = 'ACTIVE' | 'MAINTENANCE' | 'INACTIVE';

export interface Driver {
  id: number;
  fullName: string;
  licenseNumber: string;
  phone: string;
  licenseExpiry: string;
  address: string | null;
}

export interface BusRoute {
  id: number;
  routeCode: string;
  name: string;
  startPoint: string;
  endPoint: string;
  stops: string | null;
  monthlyFee: number;
}

export interface Bus {
  id: number;
  registrationNumber: string;
  model: string | null;
  capacity: number;
  occupiedSeats: number;
  availableSeats: number;
  status: BusStatus;
  driverId: number | null;
  driverName: string | null;
  driverPhone: string | null;
  routeId: number | null;
  routeCode: string | null;
  routeName: string | null;
}

export interface BusAllocation {
  id: number;
  studentId: number;
  studentName: string;
  admissionNumber: string;
  className: string | null;
  busId: number;
  busRegistrationNumber: string;
  routeId: number | null;
  routeName: string | null;
  monthlyFee: number | null;
  pickupStop: string | null;
  startDate: string;
  endDate: string | null;
  active: boolean;
}

// ---------------- fees ----------------
export type FeeType = 'TUITION' | 'ADMISSION' | 'EXAM' | 'LIBRARY' | 'TRANSPORT' | 'SPORTS' | 'OTHER';
export type PaymentStatus = 'PENDING' | 'PAID' | 'PARTIALLY_PAID' | 'OVERDUE';
export type PaymentMethod = 'CASH' | 'CARD' | 'UPI' | 'BANK_TRANSFER' | 'SIMULATED_ONLINE';

export interface FeeStructure {
  id: number;
  classId: number;
  className: string;
  feeType: FeeType;
  amount: number;
  academicYear: string;
  description: string | null;
}

export interface Fee {
  id: number;
  studentId: number;
  studentName: string;
  admissionNumber: string;
  feeStructureId: number | null;
  feeType: FeeType | null;
  description: string;
  amountDue: number;
  amountPaid: number;
  balance: number;
  dueDate: string;
  status: PaymentStatus;
  createdAt: string;
}

export interface FeePayment {
  id: number;
  feeId: number;
  feeDescription: string;
  studentId: number;
  studentName: string;
  amount: number;
  paymentDate: string;
  method: PaymentMethod;
  transactionRef: string;
  receiptNumber: string;
  recordedBy: string;
  remarks: string | null;
  feeStatus: PaymentStatus;
  remainingBalance: number;
}

export interface Receipt {
  schoolName: string;
  receiptNumber: string;
  paymentDate: string;
  studentId: number;
  studentName: string;
  admissionNumber: string;
  className: string;
  sectionName: string;
  feeDescription: string;
  amountDue: number;
  amountPaidNow: number;
  totalPaid: number;
  balance: number;
  feeStatus: PaymentStatus;
  method: PaymentMethod;
  transactionRef: string;
  recordedBy: string;
}

// ---------------- attendance ----------------
export type AttendanceStatus = 'PRESENT' | 'ABSENT' | 'LATE' | 'LEAVE';

export interface AttendanceRecord {
  id: number | null;
  personId: number;
  personName: string;
  rollNumber: number | null;
  date: string;
  status: AttendanceStatus | null;
  remarks: string | null;
  markedBy: string | null;
  sectionId: number | null;
  sectionName: string | null;
}

export interface DailyAttendance {
  date: string;
  sectionId: number | null;
  sectionName: string | null;
  total: number;
  present: number;
  absent: number;
  late: number;
  leave: number;
  unmarked: number;
  records: AttendanceRecord[];
}

export interface MonthlyReportRow {
  personId: number;
  rollNumber: number | null;
  name: string;
  present: number;
  absent: number;
  late: number;
  leave: number;
  totalMarkedDays: number;
  attendancePercentage: number;
}

export interface MonthlyReport {
  year: number;
  month: number;
  sectionId: number | null;
  sectionName: string;
  rows: MonthlyReportRow[];
}

// ---------------- dashboard ----------------
export interface DashboardStats {
  totalStudents: number;
  activeStudents: number;
  totalTeachers: number;
  totalClasses: number;
  totalBookTitles: number;
  totalBookCopies: number;
  booksIssued: number;
  overdueBooks: number;
  totalBuses: number;
  activeBuses: number;
  studentsUsingTransport: number;
  outstandingFees: number;
  collectedThisMonth: number;
  overdueFees: number;
  todayPresent: number;
  todayAbsent: number;
  todayMarked: number;
  generatedAt: string;
}

export interface Notification {
  id: number;
  recipientType: 'STUDENT' | 'STAFF';
  recipientId: number | null;
  title: string;
  message: string;
  read: boolean;
  createdAt: string;
}

export interface AuditLog {
  id: number;
  eventId: string;
  eventType: string;
  entityType: string;
  entityId: string;
  sourceTopic: string;
  details: string;
  createdAt: string;
}
