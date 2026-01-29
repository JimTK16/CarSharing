package carsharing;

import org.h2.jdbcx.JdbcDataSource;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {
    private static final String DB_URL_PREFIX = "jdbc:h2:./src/carsharing/db/";

    public static void main(String[] args) {
        //1. Handle arguments
        String databaseFileName = "carsharing";
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("-databaseFileName") && args.length > i + 1) {
                databaseFileName = args[i + 1];
            }
        }

        //2. Initialize databse & DAO
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setUrl(DB_URL_PREFIX + databaseFileName + ";AUTO_SERVER=TRUE");
        DbCompanyDao dbCompanyDao = new DbCompanyDao(dataSource);

        //3. Start application logic
        MenuController menu = new MenuController(dbCompanyDao);
        menu.run();

    }

    // UI / CONTROLLER LAYER
    public static class MenuController {
        private final DbCompanyDao companyDao;
        private final Scanner sc;

        public MenuController(DbCompanyDao companyDao) {
            this.companyDao = companyDao;
            this.sc = new Scanner(System.in);
        }

        public void run() {
            boolean running = true;
            while (running) {
                printLogInMenu();
                int input = getIntInput();

                switch (input) {
                    case 1:
                        handleManagerMenu();
                        break;
                    case 2:
                        showCustomerListAndSelect();
                        break;
                    case 3:
                        createCustomer();
                        break;
                    case 0:
                        running = false;
                        break;
                    default:
                        System.out.println("Please select a valid option");
                }
            }
        }

        private void handleManagerMenu() {
            boolean back = false;
            while (!back) {
                printManagerMenu();
                int input = getIntInput();
                switch (input) {
                    case 1:
                        showCompanyListAndSelect();
                        break;
                    case 2:
                        createCompany();
                        break;
                    case 0:
                        back = true;
                        break;
                    default:
                        System.out.println("Please select a valid option");

                }
            }
        }

        private void showCompanyListAndSelect() {
            List<Company> companies = companyDao.findAllCompany();
            if (companies.isEmpty()) {
                System.out.println("\nThe company list is empty!");
            } else {
                printCompanyList(companies);
                int input = getIntInput();
                if (input == 0) {
                    return;
                }

                if (input > 0 && input <= companies.size()) {
                    Company selected = companies.get(input - 1);
                    handleCompanyMenu(selected);
                } else {
                    System.out.println("Please select a valid option");
                }
            }
        }

        private void createCompany() {
            System.out.println("\nEnter the company name:");
            String name = sc.nextLine()
                            .trim();
            companyDao.addCompany(new Company(0, name));
            System.out.println("The company was created!");
        }

        private void handleCompanyMenu(Company company) {
            System.out.printf("\n'%s' company\n", company.getName());
            boolean back = false;
            while (!back) {
                printCompanyMenu();
                int input = getIntInput();
                switch (input) {
                    case 1:
                        showCarList(company.getId());
                        break;
                    case 2:
                        createCar(company);
                        break;
                    case 0:
                        back = true;
                        break;
                    default:
                        System.out.println("Please select a valid option");
                }
            }
        }

        private void showCarList(int companyId) {
            List<Car> cars = companyDao.findAllCar(companyId);
            if (cars.isEmpty()) {
                System.out.println("\nThe car list is empty!");
            } else {
                System.out.println("\nCar list:");
                for (int i = 0; i < cars.size(); i++) {
                    System.out.printf("%d. %s\n", i + 1, cars.get(i)
                                                             .getName());
                }
            }
        }

        private void createCar(Company company) {
            System.out.println("\nEnter the car name:");
            String carName = sc.nextLine()
                               .trim();
            companyDao.addCar(new Car(0, company.getId(), carName));
            System.out.println("The car was added!");
        }

        private void showCustomerListAndSelect() {
            List<Customer> customers = companyDao.findAllCustomer();

            if (customers.isEmpty()) {
                System.out.println("\nThe customer list is empty!");
            } else {
                printCustomerList(customers);
                int input = getIntInput();
                if (input == 0) {
                    return;
                }

                if (input > 0 && input <= customers.size()) {
                    Customer selected = customers.get(input - 1);
                    handleCustomerMenu(selected);
                } else {
                    System.out.println("Please select a valid option");
                }
            }
        }

        private void handleCustomerMenu(Customer customer) {
            boolean back = false;
            while (!back) {
                customer = companyDao.findCustomerById(customer.getId());
                printCustomerMenu();
                int input = getIntInput();
                switch (input) {
                    case 1:
                        handleRentACar(customer);
                        break;
                    case 2:
                        handleReturnACar(customer);
                        break;
                    case 3:
                        showRentedCar(customer);
                        break;
                    case 0:
                        back = true;
                        break;
                    default:
                        System.out.println("Please select a valid option");
                }
            }
        }

        private void handleRentACar(Customer customer) {
            if (customer.getRentedCarId() != 0) {
                System.out.println("You've already rented a car!");
            } else {
                List<Company> companies = companyDao.findAllCompany();
                if (companies.isEmpty()) {
                    System.out.println("The company list is empty!");
                } else {
                    boolean back = false;
                    while (!back) {
                        printCompanyList(companies);
                        int input = getIntInput();

                        if (input == 0) {
                            back = true;
                        } else if (input > 0 && input <= companies.size()) {
                            // FIX: Use input as List Index
                            Company selected = companies.get(input - 1);

                            handlePickingACar(selected, customer);

                            // After returning from picking a car, we exit the company selection loop
                            // regardless of whether they rented or not (standard menu flow).
                            back = true;
                        } else {
                            System.out.println("Please select a valid option");
                        }
                    }
                }
            }
        }

        private void handlePickingACar(Company company, Customer customer) {
            List<Car> availableCars = companyDao.findAvailableCar(company.getId());
            if (availableCars.isEmpty()) {
                System.out.printf("No available cars in the '%s' company\n", company.getName());
            } else {
                boolean back = false;
                while (!back) {
                    printAvailableCar(availableCars);
                    int input = getIntInput();
                    if (input == 0) return;
                    if (input > 0 && input <= availableCars.size()) {
                        Car selectedCar = availableCars.get(input - 1);

                        System.out.printf("You rented %s\n", selectedCar.getName());
                        companyDao.updateCustomer(customer, selectedCar.getId());
                        back = true;
                    } else {
                        System.out.println("Please select a valid option");
                    }
                }
            }
        }

        private void handleReturnACar(Customer customer) {
            int rentedCarId = customer.getRentedCarId();
            if (rentedCarId == 0) {
                System.out.println("You didn't rent a car!");
            } else {
                System.out.println("You've returned a rented car!");
                companyDao.updateCustomer(customer, 0);
            }
        }

        private void showRentedCar(Customer customer) {
            int rentedCarId = customer.getRentedCarId();
            if (rentedCarId == 0) {
                System.out.println("You didn't rent a car!");
            } else {
                Car car = companyDao.findCarById(rentedCarId);
                System.out.println("Your rented car:");
                System.out.println(car.getName());
                System.out.println("Company:");
                System.out.println(companyDao.findCompanyById(car.getCompanyId())
                                             .getName());
            }
        }


        private void createCustomer() {
            System.out.println("\nEnter the customer name:");
            String name = sc.nextLine()
                            .trim();
            companyDao.addCustomer(new Customer(0, name, 0));
            System.out.println("The customer was added!");
        }

        // helper methods
        private int getIntInput() {
            try {
                String line = sc.nextLine();
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                return -1;
            }

        }

        private static void printLogInMenu() {
            System.out.println("1. Log in as a manager");
            System.out.println("2. Log in as a customer");
            System.out.println("3. Create a customer");
            System.out.println("0. Exit");
        }

        private static void printManagerMenu() {
            System.out.println("\n1. Company list");
            System.out.println("2. Create a company");
            System.out.println("0. Back");
        }

        private static void printCompanyMenu() {
            System.out.println("1. Car list");
            System.out.println("2. Create a car");
            System.out.println("0. Back");
        }

        private static void printCustomerMenu() {
            System.out.println("1. Rent a car");
            System.out.println("2. Return a rented car");
            System.out.println("3. My rented car");
            System.out.println("0. Back");
        }

        private static void printCompanyList(List<Company> companies) {
            System.out.println("\nChoose the company:");
            for (int i = 0; i < companies.size(); i++) {
                System.out.printf("%d. %s\n", i + 1, companies.get(i)
                                                              .getName());
            }
            System.out.println("0. Back");
        }

        private static void printAvailableCar(List<Car> cars) {
            System.out.println("\nChoose a car:");
            for (int i = 0; i < cars.size(); i++) {
                System.out.printf("%d. %s\n", i + 1, cars.get(i)
                                                         .getName());
            }

            System.out.println("0. Back");
        }

        private static void printCustomerList(List<Customer> customers) {
            System.out.println("\nChoose a customer:");

            for (int i = 0; i < customers.size(); i++) {
                System.out.printf("%d. %s\n", i + 1, customers.get(i)
                                                              .getName());
            }

            System.out.println("0. Back");
        }
    }

// DOMAIN MODELS

    public static class Company {
        private String name;
        private int id;

        public Company(int id, String name) {
            this.name = name;
            this.id = id;
        }

        public String getName() {
            return this.name;
        }

        public int getId() {
            return this.id;
        }
    }

    public static class Customer {
        private String name;
        private int id;
        private int rentedCarId;

        public Customer(int id, String name, int rentedCarId) {
            this.name = name;
            this.id = id;
            this.rentedCarId = rentedCarId;
        }

        public String getName() {
            return this.name;
        }

        public int getId() {
            return this.id;
        }

        public int getRentedCarId() {
            return this.rentedCarId;
        }

        public void rentCar(int carId) {
            this.rentedCarId = carId;
        }

        public void returnCar() {
            this.rentedCarId = 0;
        }
    }

    public static class Car {
        private String name;
        private int id;
        private int companyId;

        public Car(int id, int companyId, String name) {
            this.name = name;
            this.id = id;
            this.companyId = companyId;
        }

        public String getName() {
            return this.name;
        }

        public int getId() {
            return this.id;
        }

        public int getCompanyId() {
            return this.companyId;
        }
    }

//=============================================
//DAO / DATABASE LAYER
//=============================================

    // Functional interface for generic mapping
    @FunctionalInterface
    public interface RowMapper<T> {
        T mapRow(ResultSet rs) throws SQLException;
    }

    public static class DbClient {
        private final JdbcDataSource dataSource;

        public DbClient(JdbcDataSource dataSource) {
            this.dataSource = dataSource;
        }

        // Uses PreparedStatement and varargs(Object...args)
        public void run(String sql, Object... args) {
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {

                // Set parameters dynamically
                for (int i = 0; i < args.length; i++) {
                    pstmt.setObject(i + 1, args[i]);
                }
                pstmt.executeUpdate();

            } catch (SQLException e) {
                e.printStackTrace();
            }

        }

        // Generic method to handle ANY select query
        public <T> List<T> selectForList(String sql, RowMapper<T> mapper, Object... args) {
            List<T> result = new ArrayList<>();

            try (Connection conn = dataSource.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {

                for (int i = 0; i < args.length; i++) {
                    pstmt.setObject(i + 1, args[i]);
                }

                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        result.add(mapper.mapRow(rs));
                    }
                }

            } catch (SQLException e) {
                e.printStackTrace();
            }

            return result;
        }

        //Helper for single object retrieval

        public <T> T selectOne(String sql, RowMapper<T> mapper, Object... args) {
            List<T> list = selectForList(sql, mapper, args);

            if (list.isEmpty()) return null;
            if (list.size() > 1) throw new IllegalStateException("Query return more than one object");
            return list.getFirst();
        }
    }

    public static class DbCompanyDao {
        private static final String CREATE_COMPANY_TABLE = "CREATE TABLE IF NOT EXISTS COMPANY(" +
                "ID INTEGER AUTO_INCREMENT PRIMARY KEY," +
                "NAME VARCHAR(255) UNIQUE NOT NULL);";
        private static final String SELECT_ALL_COMPANY = "SELECT * FROM COMPANY";
        private static final String SELECT_COMPANY_BY_ID = "SELECT * FROM COMPANY WHERE id = ?";
        private static final String INSERT_COMPANY = "INSERT INTO COMPANY (NAME) VALUES (?)";

        private static final String CREATE_CAR_TABLE = "CREATE TABLE IF NOT EXISTS CAR(" +
                "ID INTEGER AUTO_INCREMENT PRIMARY KEY," +
                "NAME VARCHAR(255) UNIQUE NOT NULL," +
                "COMPANY_ID INTEGER NOT NULL REFERENCES COMPANY(ID));";
        private static final String SELECT_ALL_CAR_BY_COMPANY = "SELECT * FROM CAR WHERE COMPANY_ID =?";
        private static final String SELECT_AVAILABLE_CAR = "SELECT CAR.* FROM CAR " +
                "LEFT JOIN CUSTOMER ON CAR.ID = CUSTOMER.RENTED_CAR_ID " +
                "WHERE CAR.COMPANY_ID = ? " +
                "AND CUSTOMER.ID IS NULL";
        private static final String SELECT_CAR_BY_ID = "SELECT * FROM CAR WHERE id = ?";
        private static final String INSERT_CAR = "INSERT INTO CAR (COMPANY_ID, NAME) VALUES (?, ?)";

        private static final String CREATE_CUSTOMER_TABLE = "CREATE TABLE IF NOT EXISTS CUSTOMER(" +
                "ID INTEGER AUTO_INCREMENT PRIMARY KEY," +
                "NAME VARCHAR(255) UNIQUE NOT NULL," +
                "RENTED_CAR_ID INTEGER REFERENCES CAR(ID));";
        private static final String SELECT_ALL_CUSTOMER = "SELECT * FROM CUSTOMER";
        private static final String SELECT_CUSTOMER_BY_ID = "SELECT * FROM CUSTOMER WHERE id = ?";
        private static final String INSERT_CUSTOMER = "INSERT INTO CUSTOMER (NAME) VALUES (?)";
        private static final String UPDATE_CUSTOMER = "UPDATE CUSTOMER " +
                "SET RENTED_CAR_ID = NULLIF(?, 0) " +
                "WHERE ID = (?)";

        private final DbClient dbClient;

        public DbCompanyDao(JdbcDataSource dataSource) {
            this.dbClient = new DbClient(dataSource);

            dbClient.run(CREATE_COMPANY_TABLE);
            dbClient.run(CREATE_CAR_TABLE);
            dbClient.run(CREATE_CUSTOMER_TABLE);
        }


        public List<Company> findAllCompany() {
            return dbClient.selectForList(SELECT_ALL_COMPANY, rs -> new Company(rs.getInt("ID"), rs.getString("NAME")));
        }

        public Company findCompanyById(int id) {
            return dbClient.selectOne(SELECT_COMPANY_BY_ID, rs -> new Company(rs.getInt("ID"), rs.getString("NAME")),
                                      id);
        }

        public void addCompany(Company company) {
            dbClient.run(INSERT_COMPANY, company.getName());
        }

        public List<Car> findAllCar(int companyId) {
            return dbClient.selectForList(SELECT_ALL_CAR_BY_COMPANY,
                                          rs -> new Car(rs.getInt("ID"), rs.getInt("COMPANY_ID"), rs.getString("NAME")),
                                          companyId);
        }

        public List<Car> findAvailableCar(int companyId) {
            return dbClient.selectForList(SELECT_AVAILABLE_CAR,
                                          rs -> new Car(rs.getInt("ID"), rs.getInt("COMPANY_ID"), rs.getString("NAME")),
                                          companyId);
        }

        public Car findCarById(int id) {
            return dbClient.selectOne(SELECT_CAR_BY_ID,
                                      rs -> new Car(rs.getInt("ID"), rs.getInt("COMPANY_ID"), rs.getString("NAME")),
                                      id);
        }

        public void addCar(Car car) {
            dbClient.run(INSERT_CAR, car.getCompanyId(), car.getName());
        }

        public List<Customer> findAllCustomer() {
            return dbClient.selectForList(SELECT_ALL_CUSTOMER,
                                          rs -> new Customer(rs.getInt("ID"), rs.getString("NAME"),
                                                             rs.getInt("RENTED_CAR_ID")));
        }

        public Customer findCustomerById(int id) {
            return dbClient.selectOne(SELECT_CUSTOMER_BY_ID,
                                      rs -> new Customer(rs.getInt("ID"), rs.getString("NAME"),
                                                         rs.getInt("RENTED_CAR_ID")),
                                      id);
        }

        public void addCustomer(Customer customer) {
            dbClient.run(INSERT_CUSTOMER, customer.getName());
        }

        public void updateCustomer(Customer customer, int carId) {
            dbClient.run(UPDATE_CUSTOMER, carId, customer.getId());
        }


    }

}







