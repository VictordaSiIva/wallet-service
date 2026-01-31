# Wallet Service Assignment - Requirements Analysis

## Objectives
- Create a wallet service that manages users' money
- Support operations: depositing, withdrawing, and transferring funds between users
- Approach as a real production environment

## Functional Requirements
1. **Create Wallet**: Allow the creation of wallets for users
2. **Retrieve Balance**: Retrieve the current balance of a user's wallet
3. **Retrieve Historical Balance**: Retrieve the balance of a user's wallet at a specific point in the past
4. **Deposit Funds**: Enable users to deposit money into their wallets
5. **Withdraw Funds**: Enable users to withdraw money from their wallets
6. **Transfer Funds**: Facilitate the transfer of money between user wallets

## Non-Functional Requirements
- **Mission-critical service**: Any downtime would significantly impair the platform's ability to perform most operations
- **Full traceability**: Ensure full traceability of all operations to facilitate auditing of wallet balances
- **High availability and reliability**

## Technical Requirements
- Technology: Java
- REST/HTTP frameworks: At discretion
- All documentation should be in English

## Deliverables
1. Implementation of the microservice
2. Instructions on how to install, test, and run the service
3. Written explanation of design choices (functional and non-functional requirements)
4. Written explanation of any compromises or trade-offs made due to time constraints

## Key Design Decisions to Address
1. **Concurrency Control**: How to handle concurrent transactions safely
2. **Audit Trail**: How to implement full traceability for auditing
3. **Historical Balance**: How to efficiently retrieve balance at a point in time
4. **Data Consistency**: ACID compliance for financial transactions
5. **Error Handling**: Comprehensive error handling for edge cases
6. **Testing Strategy**: Unit, integration, and possibly end-to-end tests
