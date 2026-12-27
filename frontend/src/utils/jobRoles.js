// Must match the backend enum com.workpulse.domain.JobRole (code = enum name). A job title is a profile label only; it never grants permissions.
export const JOB_ROLES = [
  ['IT_ADMIN', 'IT Admin'], ['HR', 'HR'], ['CUSTOMER_SUPPORT', 'Customer Support'], ['SOFTWARE_DEVELOPER', 'Software Developer'], ['QA_ENGINEER', 'QA Engineer'], ['DEVOPS_ENGINEER', 'DevOps Engineer'],
  ['UI_UX_DESIGNER', 'UI/UX Designer'], ['SALES_EXECUTIVE', 'Sales Executive'], ['MARKETING', 'Marketing'], ['FINANCE_ACCOUNTS', 'Finance & Accounts'], ['OPERATIONS', 'Operations'], ['PROJECT_MANAGER', 'Project Manager'], ['OTHER', 'Other'],
]
export const jobRoleLabel = (code) => JOB_ROLES.find(([c]) => c === code)?.[1] || code
