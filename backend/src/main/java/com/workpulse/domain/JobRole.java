package com.workpulse.domain;
/** Job title picked at sign-up. It is a profile label only - it never grants permissions (every approved account is an EMPLOYEE). */
public enum JobRole {
  IT_ADMIN("IT Admin"), HR("HR"), CUSTOMER_SUPPORT("Customer Support"), SOFTWARE_DEVELOPER("Software Developer"), QA_ENGINEER("QA Engineer"), DEVOPS_ENGINEER("DevOps Engineer"),
  UI_UX_DESIGNER("UI/UX Designer"), SALES_EXECUTIVE("Sales Executive"), MARKETING("Marketing"), FINANCE_ACCOUNTS("Finance & Accounts"), OPERATIONS("Operations"), PROJECT_MANAGER("Project Manager"), OTHER("Other");
  private final String label;
  JobRole(String label) { this.label = label; }
  public String label() { return label; }
}
