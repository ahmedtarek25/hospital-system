package com.mycompany.hospitalsystem.backend.pharmacy;

import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectStreamClass;

import com.mycompany.hospitalsystem.backend.fileManagement.Repository;

final class PharmacyRepository extends Repository<PharmacyService.SaveData> {

    PharmacyRepository(String filePath) {
        super(filePath);
    }

    @Override
    protected ObjectInputStream createObjectInputStream(InputStream inputStream)
            throws IOException {
        return new ObjectInputStream(inputStream) {
            @Override
            protected ObjectStreamClass readClassDescriptor()
                    throws IOException, ClassNotFoundException {
                ObjectStreamClass descriptor = super.readClassDescriptor();
                Class<?> replacement = legacyClass(descriptor.getName());
                return replacement == null ? descriptor : ObjectStreamClass.lookup(replacement);
            }
        };
    }

    private static Class<?> legacyClass(String name) throws ClassNotFoundException {
        switch (name) {
            case "com.mycompany.hospitalsystem.pharmacy.PharmacyService$SaveData":
                return PharmacyService.SaveData.class;
            case "com.mycompany.hospitalsystem.pharmacy.Medication":
                return Medication.class;
            case "com.mycompany.hospitalsystem.pharmacy.Prescription":
                return Prescription.class;
            case "com.mycompany.hospitalsystem.pharmacy.PrescriptionItem":
                return PrescriptionItem.class;
            case "com.mycompany.hospitalsystem.pharmacy.PrescriptionStatus":
                return PrescriptionStatus.class;
            default:
                return null;
        }
    }
}
