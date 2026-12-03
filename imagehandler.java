package p2;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Scanner;

class ImageHandler {

    // images are saved in a folder inside the user's home folder (works on any computer)
    static String DOWNLOAD_DIR = System.getProperty("user.home") + File.separator + "Downloaded_Hostel_Images";


    static class BSTNode {
        String name;
        BSTNode left, right;

        BSTNode(String name) {
            this.name = name;
        }
    }

    static class ImageBST {
        BSTNode root;

        void insert(String name) {
            root = insertRec(root, name);
        }

        private BSTNode insertRec(BSTNode root, String name) {
            if (root == null) return new BSTNode(name);
            if (name.compareToIgnoreCase(root.name) < 0)
                root.left = insertRec(root.left, name);
            else if (name.compareToIgnoreCase(root.name) > 0)
                root.right = insertRec(root.right, name);
            return root;
        }

        boolean search(String name) {
            return searchRec(root, name);
        }

        private boolean searchRec(BSTNode root, String name) {
            if (root == null) return false;
            if (root.name.equalsIgnoreCase(name)) return true;
            return name.compareToIgnoreCase(root.name) < 0
                    ? searchRec(root.left, name)
                    : searchRec(root.right, name);
        }
    }



    public static boolean deleteImageByName(String imageName) {
        try (Connection con = DBConnection.getConnection()) {
            String sql = "DELETE FROM hostel_images WHERE image_name = ?";
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setString(1, imageName);
            int rows = pst.executeUpdate();

            if (rows > 0) {
                System.out.println("Deleted image: " + imageName);
                return true;
            }
            System.out.println("Image not found.");
        } catch (Exception e) {
            System.out.println("Error deleting image: " + e.getMessage());
        }
        return false;
    }

    public static boolean insertSingleImageByPath(String imagePath) {
        try (Connection con = DBConnection.getConnection()) {
            File file = new File(imagePath);
            if (!file.isFile()) {
                System.out.println("File not found: " + imagePath);
                return false;
            }

            FileInputStream fis = new FileInputStream(file);
            String sql = "INSERT INTO hostel_images (image_name, image_data) VALUES (?, ?)";
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setString(1, file.getName());
            pst.setBinaryStream(2, fis, (int) file.length());
            pst.executeUpdate();
            fis.close();
            pst.close();

            System.out.println("Inserted image: " + file.getName());
            return true;
        } catch (Exception e) {
            System.out.println("Error inserting image: " + e.getMessage());
        }
        return false;
    }

    public static void downloadHostelImages(Scanner sc) {
        try (Connection con = DBConnection.getConnection()) {
            String sql = "SELECT image_name, image_data FROM hostel_images";
            Statement stmt = con.createStatement();
            ResultSet rs = stmt.executeQuery(sql);

            File dir = new File(DOWNLOAD_DIR);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            ImageBST bst = new ImageBST();

            while (rs.next()) {
                String fileName = rs.getString("image_name");
                InputStream input = rs.getBinaryStream("image_data");

                File file = new File(dir, fileName);
                FileOutputStream output = new FileOutputStream(file);

                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = input.read(buffer)) != -1) {
                    output.write(buffer, 0, bytesRead);
                }

                input.close();
                output.close();

                System.out.println("Downloaded: " + file.getAbsolutePath());


                bst.insert(fileName);
            }

            rs.close();
            stmt.close();

            System.out.println("All hostel images downloaded to: " + dir.getAbsolutePath());


            System.out.print("Do you want to search an image by name? (yes/no): ");
            String searchChoice = sc.nextLine();

            if (searchChoice.trim().equalsIgnoreCase("yes")) {
                System.out.print("Enter image name to search (e.g., Hostel_1.jpeg): ");
                String nameToSearch = sc.nextLine().trim();

                if (bst.search(nameToSearch)) {
                    System.out.println("Image '" + nameToSearch + "' exists in the database.");
                } else {
                    System.out.println("Image not found.");
                }
            }

        } catch (Exception e) {
            System.out.println("Error downloading images: " + e.getMessage());
        }
    }
}

