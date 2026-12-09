package academy.facilities;

public class Equipment {

    private String equipmentId;
    private String equipmentName;
    private String category;
    private int quantity;
    private String condition;
    private String location;

    public Equipment(String equipmentId, String equipmentName,
                     String category, int quantity,
                     String condition, String location) {

        this.equipmentId = equipmentId;
        this.equipmentName = equipmentName;
        this.category = category;
        this.quantity = quantity;
        this.condition = condition;
        this.location = location;
    }

    public String getEquipmentId() {
        return equipmentId;
    }

    public String getEquipmentName() {
        return equipmentName;
    }

    public String getCategory() {
        return category;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getCondition() {
        return condition;
    }

    public String getLocation() {
        return location;
    }

    public void setEquipmentName(String equipmentName) {
        this.equipmentName = equipmentName;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public void setCondition(String condition) {
        this.condition = condition;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    @Override
    public String toString() {
        return equipmentId + " - " + equipmentName;
    }
}