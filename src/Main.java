import java.io.*;
import java.util.ArrayList;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.AEADBadTagException;
import java.util.Base64;
import java.security.SecureRandom;
import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;
import java.nio.charset.StandardCharsets;

public class Main {

    static SecretKeySpec secretKey;
    static SecureRandom rng = new SecureRandom();
    static String targetStatement = "Hello World";
    /* the targetStatement is used to verify whether or not the entered masterPassword is correct
    * it is encrypted and stored along with its nonce in lines 2 and 3 of data.txt
    * if, when decrypted, it returns "Hello World", that's confirmation that the masterPassword is correct
     */

    public static void main(String[] args) {
        IO.println("Welcome to the Password Manager.");

        ArrayList<String> fileContents;

        try {
            fileContents = getAll();
        } catch (IllegalStateException e) {
            IO.println("Failed to read file");
            e.printStackTrace();
            return;
        }

        // login
        if (fileContents.isEmpty()) { // if file is empty, no salt has been added yet, meaning that this is the user's first session
            IO.println("Welcome to the Password Manager! Please create a master password for this account.");
            IO.println("This master password is what you'll need to access all the passwords stored in the Password Manager.");
            String masterPassword;
            while (true) {
                masterPassword = IO.readln("Enter master password: ");
                if (isCommonPassword(masterPassword)) {
                    String confirm = IO.readln("This password is in the list of the 100,000 most used passwords. Are you sure that you want to set this as your master password? Type 'YES' (case-sensitive) if you do, anything else if you don't: ");
                    if (confirm.equals("YES")) {
                        break;
                    }
                } else {
                    break;
                }
            }
            String salt = generateSalt();
            secretKey = deriveKey(masterPassword, salt);
            initialAdd(salt);
        } else {
            while (true) {
                String masterPassword = IO.readln("Enter master password: ");
                SecretKeySpec tempSK = deriveKey(masterPassword, getSalt());
                boolean success = authenticate(tempSK);
                if (success) {
                    IO.println("Logged in successfully");
                    secretKey = tempSK;
                    break;
                } else {
                    IO.println("Incorrect Password - Try again");
                }
            }
        }

        while (true) {
            int op;
            while (true) {
                try {
                    op = Integer.parseInt(IO.readln("Enter your operation (1 = add password, 2 = get password, " +
                            "3 = edit password, 4 = delete password, 5 = exit): "));
                    if (op < 1 || op > 5) {
                        IO.println("Invalid Operation");
                    } else {
                        break;
                    }
                } catch (NumberFormatException e) {
                    IO.println("Invalid Operation");
                }
            }

            switch (op) {
                // adding a password to the database
                case 1 -> {
                    String app = IO.readln("Enter the name of the app: ");
                    String pwd = IO.readln("Enter the password you have for this app: ");
                    if (getFromFile(app) == null) {
                        addToFile(app, pwd);
                    } else {
                        IO.println("You already added this app. If you want to change the app's password, edit it instead.");
                    }
                    if (isCommonPassword(pwd)) {
                        IO.println("Your password has been detected in the 100,000 most common passwords list. This makes it easy to hack into your account. It is recommended that you change it as soon as soon as possible.");
                    }
                    // user is recommended to change the password if it's detected to be a common password, though the program will still accept the entry
                }

                // getting a password from the database
                case 2 -> {
                    String app = IO.readln("Enter the name of the app: ");
                    String pwd = getFromFile(app);
                    if (pwd == null) {
                        IO.println("Retrieval failed - this app has not been added yet");
                    } else {
                        IO.println(pwd);
                    }
                }

                // editing a password in the database
                case 3 -> {
                    String app = IO.readln("Enter the name of the app: ");
                    String pwd = IO.readln("Enter the new password that you want to set for this app: ");
                    if (editEntry(app, pwd)) {
                        IO.println("Successfully edited");
                    } else {
                        IO.println("Failure - this app has not been added yet");
                    }
                    if (isCommonPassword(pwd)) {
                        IO.println("Your password has been detected in the 100,000 most common passwords list. This makes it easy to hack into your account. It is recommended that you change it as soon as possible.");
                    }
                    // user is recommended to change the password if it's detected to be a common password, though the program will still accept the entry
                }

                // deleting a password from the database
                case 4 -> {
                    String app = IO.readln("Enter the name of the app: ");
                    if (deleteEntry(app)) {
                        IO.println("Successfully deleted");
                    } else {
                        IO.println("Failure - this app has not been added yet");
                    }
                }

                // exit from the application
                case 5 -> {
                    IO.println("Thank you for using the Password Manager.");
                    return;
                }
            }
        }
    }

    public static String getSalt() {
        try (BufferedReader br = new BufferedReader(new FileReader("data.txt"))) {
            return br.readLine();
        } catch (IOException e) {
            throw new IllegalStateException("Couldn't get salt", e);
        }
    }

    // Generates a new 16-byte salt
    public static String generateSalt() {
        byte[] byteSalt = new byte[16];
        rng.nextBytes(byteSalt);
        return Base64.getEncoder().encodeToString(byteSalt);
    }

    // Generates a new 12-byte nonce
    public static String generateNonce() {
        byte[] byteNonce = new byte[12];
        rng.nextBytes(byteNonce);
        return Base64.getEncoder().encodeToString(byteNonce);
    }

    // Generates and adds a random salt. Encrypts and adds a set statement and nonce using a random nonce.
    public static void initialAdd(String salt) {
        try (PrintWriter pw = new PrintWriter(new FileWriter("data.txt"))) {
            String nonce = generateNonce();
            pw.println(salt);
            pw.println(nonce);
            pw.println(encrypt(targetStatement, nonce));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Encrypts the info given and adds it to the file
    public static void addToFile(String app, String password) {
        String text = app + "\t" + password;
        try (PrintWriter pw = new PrintWriter(new FileWriter("data.txt", true))) {
            String nonce = generateNonce();
            pw.println(nonce);
            pw.println(encrypt(text, nonce));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Replaces the old contents of the file with the given items
    public static void addAll(ArrayList<String> lines) {
        try (PrintWriter pw = new PrintWriter(new FileWriter("data.txt"))) {
            for (String line : lines) {
                pw.println(line);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Retrieve the given app's password from the file - output "null" if the app wasn't found in the database
    public static String getFromFile(String app) {
        String out = null;
        try (BufferedReader br = new BufferedReader(new FileReader("data.txt"))) {
            for (int i = 0; i < 3; i++) {
                br.readLine(); // skips the first three lines (salt, nonce of targetStatement, targetStatement) since they are not needed for this function
            }
            String nonce = br.readLine();
            String text = br.readLine();
            while (nonce != null && text != null) {
                String[] info = decrypt(text, nonce, secretKey).split("\t", 2);
                if (info[0].equals(app)) {
                    out = info[1];
                    break;
                }
                nonce = br.readLine();
                text = br.readLine();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return out;
    }

    // Returns all contents of the file in an ArrayList, still encrypted
    public static ArrayList<String> getAll() {
        ArrayList<String> out = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader("data.txt"))) {
            String line = br.readLine();
            while (line != null) {
                out.add(line);
                line = br.readLine();
            }
        } catch (Exception e) {
            throw new IllegalStateException("getAll() failed", e);
        }
        return out;
    }

    /*
    * Returns the index at which the given app's password is located (line number - 1)
    * If the given app is not found, it returns -1
     */
    public static int getIndex(String app) {
        int out = -1;
        try (BufferedReader br = new BufferedReader(new FileReader("data.txt"))) {
            for (int i = 0; i < 3; i++) {
                br.readLine(); // 3 line skip
            }
            String nonce = br.readLine();
            String line = br.readLine();
            int i = 4;
            while (nonce != null && line != null) {
                String[] info = decrypt(line, nonce, secretKey).split("\t", 2);
                if (info[0].equals(app)) {
                    out = i;
                    break;
                }
                nonce = br.readLine();
                line = br.readLine();
                i += 2;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return out;
    }

    /*
    * Attempts to delete the given app and its password from the database
    * Returns true if it was successful, false if it wasn't
     */
    public static boolean deleteEntry(String app) {
        int delIndex = getIndex(app);
        if (delIndex == -1) {
            return false;
        } else {
            ArrayList<String> lines = getAll();
            lines.remove(delIndex-1); // removes the nonce, which is one line before the password
            lines.remove(delIndex-1); // the password has now moved back one spot due to the removed nonce, so password is located at delIndex - 1
            addAll(lines);
            return true;
        }
    }

    /*
     * Attempts to edit the given app's password to the given password
     * Returns true if it was successful, false if it wasn't
     */
    public static boolean editEntry(String app, String newPassword) {
        int editIndex = getIndex(app);
        if (editIndex == -1) {
            return false;
        } else {
            ArrayList<String> lines = getAll();
            // editIndex = index of password, editIndex - 1 = index of nonce
            String[] toEdit = decrypt(lines.get(editIndex), lines.get(editIndex-1), secretKey).split("\t", 2);
            toEdit[1] = newPassword;
            lines.set(editIndex - 1, generateNonce()); // since you shouldn't ever reuse a nonce while encrypting in AES
            lines.set(editIndex, encrypt(toEdit[0] + "\t" + toEdit[1], lines.get(editIndex - 1)));
            addAll(lines);
            return true;
        }
    }

    // Decrypts the given encrypted text using javax.crypto using a given secretKey
    public static String decrypt(String encryptedText, String nonce, SecretKeySpec secretKey) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            byte[] src = Base64.getDecoder().decode(nonce);
            GCMParameterSpec params = new GCMParameterSpec(128, src);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, params);
            byte[] byteEncryptedText = Base64.getDecoder().decode(encryptedText);
            byte[] output = cipher.doFinal(byteEncryptedText);
            return new String(output, StandardCharsets.UTF_8);
        } catch (AEADBadTagException e) {
            return null;
        } catch (Exception e) {
            throw new IllegalStateException("Failed decrypt", e);
        }
    }

    // Encrypts the given text using javax.crypto using a given nonce
    public static String encrypt(String textToEncrypt, String nonce) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            byte[] src = Base64.getDecoder().decode(nonce);
            GCMParameterSpec params = new GCMParameterSpec(128, src);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, params);
            byte[] byteText = textToEncrypt.getBytes(StandardCharsets.UTF_8);
            byte[] output = cipher.doFinal(byteText);
            return Base64.getEncoder().encodeToString(output);
        } catch (Exception e) {
            IO.println("Failed encryption");
            throw new IllegalStateException("Encrypt failed", e);
        }
    }

    public static SecretKeySpec deriveKey(String strMasterPassword, String strSalt) {
        /*
        * iterationCount is the number of calculations that PBKDF2 does
        * The purpose of having several calculations is to deliberately create a short delay in verifying the password
        * This makes brute-force password guessing much harder
        * The chosen iterationCount is high enough for it to make it hard to brute-force guess the password
        * While also being low enough that it doesn't inconvenience the user too much
         */
        int iterationCount = 1000000;
        int keyLength = 256;
        byte[] salt = Base64.getDecoder().decode(strSalt);
        char[] masterPassword = strMasterPassword.toCharArray();
        PBEKeySpec keyInfo = new PBEKeySpec(masterPassword, salt, iterationCount, keyLength);
        byte[] secretKey = null;
        try {
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            secretKey = skf.generateSecret(keyInfo).getEncoded();
        } catch (NoSuchAlgorithmException e1) {
            throw new IllegalStateException("No Such Algorithm", e1);
        } catch (InvalidKeySpecException e2) {
            throw new IllegalStateException("Invalid KeySpec", e2);
        }
        SecretKeySpec AESKey = new SecretKeySpec(secretKey, "AES");
        return AESKey;
    }

    public static boolean authenticate(SecretKeySpec secretKey) {
        try (BufferedReader br = new BufferedReader(new FileReader("data.txt"))) {
            br.readLine(); // skip line 1, since the salt is irrelevant here
            String nonce = br.readLine();
            String encryptedText = br.readLine();
            String text = decrypt(encryptedText, nonce, secretKey);
            if (targetStatement.equals(text)) {
                return true;
            } else {
                return false;
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read file", e);
        }
    }

    // checks if the given password is one of the 100,000 most common passwords
    public static boolean isCommonPassword(String password) {
        try (BufferedReader br = new BufferedReader(new FileReader("100kMostCommonPasswords.txt"))) {
            // loops through exactly 100k values since the file is a constant 100k lines long and is never changed
            for (int i = 0; i < 100000; i++) {
                if (password.equals(br.readLine())) {
                    return true;
                }
            }
            return false;
        } catch (IOException e) {
            throw new IllegalStateException("Couldn't read 100kMostCommonPasswords.txt", e);
        }
    }
}