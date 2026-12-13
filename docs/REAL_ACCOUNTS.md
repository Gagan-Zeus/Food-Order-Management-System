# Real customer and admin accounts

The running application uses the accounts stored in your configured MongoDB database. It does not use demo or mocked accounts.

## Customer account

1. Start the backend and customer application.
2. Open http://localhost:5173/register.
3. Register the customer's name, email, and password.
4. Log in at http://localhost:5173/login.

Registration calls `POST /api/register`; the backend hashes the password and saves the account in the `users` collection. Login calls `POST /api/login` and returns a JWT for the real account.

## Restaurant admin account

1. Open http://localhost:5174/admin/register.
2. Register the restaurant administrator.
3. Log in at http://localhost:5174/admin/login.

Admin registration calls `POST /api/admin/auth/register`; login calls `POST /api/admin/auth/login`. The account is stored in MongoDB, and the returned admin JWT permits food editing, availability changes, and order management.

## Verify an existing real customer account

Supply an existing account's credentials only in your shell:

```bash
export TEST_REAL_EMAIL='your-existing-customer@example.com'
export TEST_REAL_PASSWORD='your-existing-password'
cd foodiesapi
./mvnw -Dtest=MasalaBoxApplicationTests test
unset TEST_REAL_EMAIL TEST_REAL_PASSWORD
```

The opt-in integration tests connect to the configured MongoDB database, verify that the account exists, and test its login. They do not create, update, or delete accounts. Do not commit real credentials.
