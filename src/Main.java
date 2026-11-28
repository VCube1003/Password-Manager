import java.io.*;
import java.util.ArrayList;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.util.Arrays;
import java.util.Base64;
import java.security.SecureRandom;
import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;

public class Main {
    public static void main(String[] args) {
        IO.println("Welcome to the Password Manager.");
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
                    addToFile(app, pwd);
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
                }
            }

            if (op == 5) {
                break;
            }
        }
    }

    // Encrypts the info given and adds it to the file
    public static void addToFile(String app, String password) {
        String text = app + "\t" + password;
        try (PrintWriter pw = new PrintWriter(new FileWriter("data.txt", true))) {
            pw.println(encrypt(text));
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
            String line = br.readLine();
            while (line != null) {
                String[] info = decrypt(line).split("\t", 2);
                if (info[0].equals(app)) {
                    out = info[1];
                    break;
                }
                line = br.readLine();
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
            e.printStackTrace();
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
            String line = br.readLine();
            int i = 0;
            while (line != null) {
                String[] info = decrypt(line).split("\t", 2);
                if (info[0].equals(app)) {
                    out = i;
                    break;
                }
                line = br.readLine();
                i++;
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
            lines.remove(delIndex);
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
            String[] toEdit = decrypt(lines.get(editIndex)).split("\t", 2);
            toEdit[1] = newPassword;
            lines.set(editIndex, encrypt(toEdit[0] + "\t" + toEdit[1]));
            addAll(lines);
            return true;
        }
    }

    // Decrypts the given encrypted text using javax.crypto
    public static String decrypt(String encryptedText) {
        return null;
        // TODO: MAKE THIS FUNCTION DECRYPT ENCRYPTED TEXT
    }

    // Encrypts the given text using javax.crypto
    public static String encrypt(String text) {
        return null;
        // TODO: MAKE THIS FUNCTION ENCRYPT TEXT
    }

    public static SecretKeySpec deriveKey(String strMasterPassword, String strSalt) {
        int iterationCount = 1000000; // just for sample, might be changed later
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
}