package com.mycompany.hospitalsystem.backend.fileManagement;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

public class Repository<T> {

    private T data;
    private String filePath;

    public Repository(String filePath) {
        this.filePath = filePath;
        this.data = loadData();
    }

    private T loadData() {
         try (ObjectInputStream in = createObjectInputStream(new FileInputStream(filePath))) {

            return (T) in.readObject();

        } catch (FileNotFoundException e) {
            return null;

        } catch (IOException | ClassNotFoundException e) {
            throw new RepositoryException("Failed to load data from file: " + filePath, e);
        }
    }

    protected ObjectInputStream createObjectInputStream(InputStream inputStream)
            throws IOException {
        return new ObjectInputStream(inputStream);
    }

    public T getData() {
        return data;
    }

    public void writeData(T data) {
        try (ObjectOutputStream out =
            new ObjectOutputStream(new FileOutputStream(filePath))) {

        out.writeObject(data);
        this.data = data;

    } catch (IOException e) {
        throw new RepositoryException(
            "Failed to write data to file: " + filePath, e);
    }  
    }
}
