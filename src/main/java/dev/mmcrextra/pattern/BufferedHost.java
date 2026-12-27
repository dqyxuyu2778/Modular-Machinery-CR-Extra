package dev.mmcrextra.pattern;

public interface BufferedHost {
    BufferedPatternQueue extraQueue();

    /** An active scope only covers the synchronous hosted refund / AE return call on this host. */
    default RefundCarrier mmcrExtra$activeRefund() { return null; }
    default RefundCarrier mmcrExtra$refundScope() { return null; }
}
