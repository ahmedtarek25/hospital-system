

import java.io.*;

public class PharmacyDataStore {
    private static final String FILE_NAME = "pharmacy-data/pharmacy.dat";

    public void save(PharmacyService service) {
        File file = new File(FILE_NAME);
        File folder = file.getParentFile();

        if (!folder.exists()) {
            folder.mkdirs();
        }

        File temp = new File(FILE_NAME + ".tmp");

        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(temp))) {
            out.writeObject(service.getSaveData());
        } catch (IOException e) {
            throw new RuntimeException("Could not save pharmacy data: " + e.getMessage());
        }

        if (file.exists()) {
            file.delete();
        }

        if (!temp.renameTo(file)) {
            throw new RuntimeException("Could not update pharmacy data file");
        }
    }

    public PharmacyService.SaveData load() {
        File file = new File(FILE_NAME);

        if (!file.exists()) {
            return null;
        }

        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(file))) {
            return (PharmacyService.SaveData) in.readObject();
        } catch (IOException | ClassNotFoundException e) {
            throw new RuntimeException("Could not load pharmacy data: " + e.getMessage());
        }
    }
}
