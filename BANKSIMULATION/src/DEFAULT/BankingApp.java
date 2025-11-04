package DEFAULT;

import java.util.Scanner;
import java.util.InputMismatchException;

public class BankingApp {

    // Inner class representing a simple bank account
    static class BankAccount {
        private double balance;
        private final String accountNumber;

        // Constructor to create a new BankAccount.
         // initialBalance The starting balance of the account.
         //accNumber The unique account number.
        
        public BankAccount(double initialBalance, String accNumber) {
            this.balance = initialBalance;
            this.accountNumber = accNumber;
            System.out.printf(" Account %s created with initial balance of rs%.2f.\n", accountNumber, balance);
        }

        //Deposits money into the account.
        //amount The amount to deposit.
         
        public void deposit(double amount) {
            if (amount <= 0) {
                System.out.println(" Deposit amount must be positive.");
                return;
            }
            balance += amount;
            System.out.printf("✅ Deposited rs%.2f. New balance: rs%.2f\n", amount, balance);
        }

        //Withdraws money from the account, handling insufficient funds.
         //InsufficientFundsException If the withdrawal amount exceeds the balance.
        
        public void withdraw(double amount) throws InsufficientFundsException {
            if (amount <= 0) {
                System.out.println(" Withdrawal amount must be positive.");
                return;
            }
            
            // Check the critical condition: over withdrawing money
            if (amount > balance) {
                double needed = amount - balance;
                // Throw the custom exception
                throw new InsufficientFundsException(
                    String.format("Withdrawal of rs%.2f failed.", amount), 
                    needed
                );
            }
            
            // If the check passes, perform the withdrawal
            balance -= amount;
            System.out.printf("✅ Withdrew rs%.2f. New balance: rs%.2f\n", amount, balance);
        }

        //Gets the current balance.
         //return The current balance.
      
        public double getBalance() {
            return balance;
        }

        // Displays the account details.
        
        public void displayStatus() {
            System.out.printf("\n--- Account Status (%s) ---\n", accountNumber);
            System.out.printf("Current Balance: rs%.2f\n", balance);
            System.out.println("--------------------------");
        }
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        
        // Initialize a new account with a starting balance
        BankAccount account = new BankAccount(500.00, "12345");
        
        account.displayStatus();

        // --- Loop Starts---
        System.out.println("\n--- Banking Simulation Starts ---");

        // Scenario 1 : Successful Deposit
        try 
        {
            double depositAmount = 250.75;
            System.out.printf("\nAttempting deposit of rs%.2f...\n", depositAmount);
            account.deposit(depositAmount);
        } 
        catch (Exception e) 
        {
            System.out.println("An unexpected error occurred during deposit: " + e.getMessage());
        }

        // Scenario  2: Successful Withdrawal
        try 
        {
            double withdrawalAmount = 100.00;
            System.out.printf("\nAttempting withdrawal of rs%.2f...\n", withdrawalAmount);
            account.withdraw(withdrawalAmount);
        } 
        catch (InsufficientFundsException e) 
        {
            System.out.println("Withdrawal blocked: " + e.getMessage());
        }
        
        account.displayStatus();

        // Scenario  3: Withdrawal that causes over withdrawing 
        try 
        {
            double largeWithdrawal = 1000.00;
            System.out.printf("\nAttempting large withdrawal of rs%.2f...\n", largeWithdrawal);
            account.withdraw(largeWithdrawal);
            
            // This line will only run if the withdrawal was successful
            System.out.println("Transaction complete."); 

        } 
        catch (InsufficientFundsException e) 
        {
            // This CATCH block is executed when the exception is THROWN in the withdraw method
            System.out.println("TRANSACTION FAILED: " + e.getMessage());
            System.out.println("Please enter a valid amount less than or equal to your balance.");
        } 
        catch (Exception e) 
        {
            // General catch for other unexpected errors
            System.out.println("An unexpected error occurred: " + e.getMessage());
        }
        
        account.displayStatus();
        
        scanner.close();
        System.out.println("--- Simulation Ends ---");
    }
}

