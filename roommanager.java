package p2;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

class RoomManager {

    /** Floor 1 = 2-Sharing, floor 2 = 3-Sharing, floor 3 = 4-Sharing (-1 if unknown). */
    static int floorFor(String roomType) {
        if (roomType == null) return -1;
        return switch (roomType.trim().toLowerCase()) {
            case "2-sharing" -> 1;
            case "3-sharing" -> 2;
            case "4-sharing" -> 3;
            default -> -1;
        };
    }

    static  int ROOMS_PER_FLOOR = 5;
    static  int[] SHARING_PER_FLOOR = {2, 3, 4}; // Floor 1, 2, 3

    public static boolean allocateRoom(Connection con, String studentId, String roomType) throws SQLException {
        int floor = floorFor(roomType);

        if (floor == -1) return false;

        // both updates (student + room) must succeed together, or neither
        con.setAutoCommit(false);
        try {
            String roomQuery = """
                SELECT room_no
                FROM hostel_rooms
                WHERE floor_no = ? AND room_type = ? AND occupied < max_capacity
                ORDER BY room_no ASC
                LIMIT 1
                FOR UPDATE
                """;

            PreparedStatement pst = con.prepareStatement(roomQuery);
            pst.setInt(1, floor);
            pst.setString(2, roomType);
            ResultSet rs = pst.executeQuery();

            if (!rs.next()) {
                con.rollback();
                return false;
            }
            int roomNo = rs.getInt("room_no");

            String updateStudent = "UPDATE student_information SET application_status = 'approved', allocated_floor = ?, allocated_room = ? WHERE student_id = ?";
            PreparedStatement update = con.prepareStatement(updateStudent);
            update.setInt(1, floor);
            update.setInt(2, roomNo);
            update.setString(3, studentId);
            update.executeUpdate();

            String updateRoom = "UPDATE hostel_rooms SET occupied = occupied + 1 WHERE floor_no = ? AND room_no = ?";
            PreparedStatement updateOcc = con.prepareStatement(updateRoom);
            updateOcc.setInt(1, floor);
            updateOcc.setInt(2, roomNo);
            updateOcc.executeUpdate();

            con.commit();
            return true;
        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
        }
    }

    public static int getVacancy(Connection con, String roomType) throws SQLException {
        int floor = floorFor(roomType);
        if (floor == -1) return 0;

        String sql = "SELECT SUM(max_capacity - occupied) AS available FROM hostel_rooms WHERE floor_no = ? AND room_type = ?";
        PreparedStatement pst = con.prepareStatement(sql);
        pst.setInt(1, floor);
        pst.setString(2, roomType);
        ResultSet rs = pst.executeQuery();

        if (rs.next()) return rs.getInt("available");
        return 0;
    }
}
