ACCOUNTANT / BILLING MODULE

This is a standalone Java Swing demo using the default package.
All .java files are in one folder. It is designed for a simple compile/run test.

Compile in PowerShell from this folder:
    javac *.java

Run:
    java Main

Demo login identity:
    Accountant ID: A001
    Username: accountant

This demo opens the billing screen directly; it does not implement login.

Included:
- Accountant extends abstract User
- Role and Module enums
- Patient and Consultation sample classes
- BillingService and Invoice
- InvoiceItem and Payment
- UNPAID, PARTIALLY_PAID, PAID invoice states
- Priced, BasePrice, DiscountDecorator, TaxDecorator
- Swing billing GUI and Main

The GUI starts with a sample patient and consultation invoice (EGP 500).
You can add invoice items, set discount/tax, and record partial/full payments.

For integration into the main hospital project:
- If User, Role, Module, Patient, or Consultation already exist, do not copy the demo versions.
- Adjust package declarations and connect BillingService to your real Patient/Consultation repositories.
- This demo keeps invoices in memory; persistent storage still needs to be connected to the project's Repository/FileRepository design.
