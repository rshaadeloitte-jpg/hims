import { useState } from "react";
import { SimpleGrid } from "@chakra-ui/react";
import { FormField, TextInput } from "../../components/ui";
import { DoctorQueue } from "./DoctorQueue";

/**
 * Doctor cabin queue (legacy assignedRoomToDoctorForQueue +
 * getAssignedPatientDetailForDoctorQueue): the doctor's waiting-room board.
 * Appointment check-ins and walk-ins land here automatically as WAITING
 * tokens; Call / Complete / No-show drive the queue API.
 */
export function DoctorCabinQueuePage() {
  const [doctorId, setDoctorId] = useState("");
  const [date, setDate] = useState(() => new Date().toISOString().slice(0, 10));
  const doctor = Number(doctorId);

  return (
    <div className="space-y-4 p-4" aria-label="doctor-cabin-queue">
      <h2 className="text-xl font-semibold">Doctor Cabin Queue</h2>
      <SimpleGrid columns={{ base: 1, sm: 2 }} gap={2} maxW="md">
        <FormField label="Doctor ID" required>
          <TextInput type="number" value={doctorId} onChange={(e) => setDoctorId(e.target.value)} placeholder="e.g. 11" />
        </FormField>
        <FormField label="Date">
          <TextInput type="date" value={date} onChange={(e) => setDate(e.target.value)} />
        </FormField>
      </SimpleGrid>
      {doctor > 0 && date ? (
        <DoctorQueue doctorId={doctor} date={date} />
      ) : (
        <p className="text-sm text-gray-400">Enter a doctor ID to see today's cabin queue.</p>
      )}
    </div>
  );
}
