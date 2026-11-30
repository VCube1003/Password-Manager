# Password-Manager

CS193 final project - building a CLI-based password manager in Java


**The Problem:**

For good security you need strong passwords

But strong passwords can be hard to remember!

A lot of people resort to using weak passwords (ex. "password"), using the same password for every account or noting them down in an unencrypted file

According to a 2026 study analysing 231 million real world leaked passwords, almost half of them (48%) could be cracked in under a minute and 60% could be cracked in under an hour.


**The Solution:**

This password manager was built as the solution to the above problem.

It allows you to store all your passwords in one place so that if you forget one, you can always prompt the application to retrieve it.

You only need to remember one password (that is, the master password to access the application).

To make sure that anyone else accessing the file can’t just access all your passwords, the passwords will be encrypted before being stored.


**How it works:**

The application derives a secret key based on two things - the master password that the user created and a random salt. 

The random salt is stored in the file and is useful to protect against attacks using rainbow tables.

The secret key, however, is not stored in the file for security reasons. It is derived whenever the user logs in with the master password. 

Whenever the user types in a new entry, the entry is encrypted with the secret key and a unique nonce (this is to stop hackers from detecting patterns in ciphertext when a password is repeated). Both the entry and the nonce are stored in the file.

When a password needs to be retrieved, the program searches through the file by decrypting entries one by one using the secret key and the stored nonce until the requested entry is found.

<img width="687" height="662" alt="Screenshot 2026-11-29 205713" src="https://github.com/user-attachments/assets/7f062bec-f249-4a62-aa14-fff418c61a4b" />

<img width="706" height="718" alt="Screenshot 2026-11-29 205917" src="https://github.com/user-attachments/assets/2264318e-62d8-4428-98c2-115aaf8b6b7c" />


**Tech Stack:**

Language: Java

Libraries: javax.crypto (encryption features), BufferedReader & PrintWriter (File I/O), Base64 (to convert encrypted text, typically outputted as a byte array, into something appendable to a file)

Data storage: Plain text file

IDE: IntelliJ


**Instructions:**

When you clone this repo, make sure to have Java installed since this program runs on Java. 

It runs on JDK 25, so make sure to have JDK 25 or a newer version of Java installed (since Java is backward compatible but not forward compatible).

No additional installations are required.

**Example run:**

An example run is given in the following Google Doc: https://docs.google.com/document/d/1SjSkp9i6YbEEksLzpyd43YITnBIRSbBWS55vlOY-kSA/edit?tab=t.0


**Roadmap:**

MVP scope:

1. Master Password login and setup - [x]

2. Core CRUD operations - [x]

3. Interactive CLI - [x]

4. Functional encryption and decryption - [x]


Future Plans (additional features):

5. Warning the user if the given password is one of the 100,000 most common passwords - [x]

6. Password strength checker (when a password is entered, it should estimate how weak or strong it is) - []

7. Random strong password generator - []

8. Upgrading the interface from an interactive CLI to a GUI for visual appeal - []


**Demo:**

https://youtu.be/5H1-M4fAIeI
