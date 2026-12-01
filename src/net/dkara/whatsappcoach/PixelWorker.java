package net.dkara.whatsappcoach;
import java.util.concurrent.*;
final class PixelWorker {
 static final Executor EXECUTOR=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"Guide pixel reader");t.setDaemon(true);return t;});
}
