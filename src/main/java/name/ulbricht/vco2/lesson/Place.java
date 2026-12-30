package name.ulbricht.vco2.lesson;

/// Something to operate in a step that is neither a control nor a jack.
public enum Place {

    /// The button that starts the sequencers.
    START,

    /// The name of the device to choose.
    DEVICE,

    /// The switch that holds a chord.
    HOLD,

    /// The selection of the rhythms.
    RHYTHMS,

    /// The button that starts and stops a recording.
    RECORD
}
