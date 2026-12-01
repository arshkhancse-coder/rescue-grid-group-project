package model;
import exception.NoUnitAvailableException;
/** Anything the dispatcher can send to an emergency. */
public interface Dispatchable {
    boolean isAvailable();
    boolean canHandle(Emergency e);
    void dispatchTo(Emergency e) throws NoUnitAvailableException;
    void markFree();
}
