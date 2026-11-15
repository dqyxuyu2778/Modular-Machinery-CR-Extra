package dev.mmcrextra;
import dev.mmcrextra.batch.BatchMath;
import dev.mmcrextra.attachment.AttachmentGraph;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class Mission3Tests {
 @Test void batchUsesMaximumTime(){assertEquals(30,BatchMath.factor(20,600));assertEquals(1,BatchMath.factor(700,600));assertEquals(1,BatchMath.factor(600,600));}
 @Test void subTickFloatDoesNotLoseBatch(){assertEquals(1000,BatchMath.factor((double)0.60F,600));assertEquals(600,BatchMath.duration((double)0.60F,1000,1,1000));}
 @Test void batchCapsAndRejectsInvalidDuration(){assertEquals(1024,BatchMath.factor(.001,72000));assertEquals(1,BatchMath.factor(Double.NaN,600));assertEquals(1,BatchMath.factor(Double.POSITIVE_INFINITY,600));assertEquals(1,BatchMath.factor(0,600));}
 @Test void partialBatchUsesActualParallelism(){assertEquals(20,BatchMath.duration(20,4,4,30));assertEquals(40,BatchMath.duration(20,5,4,30));assertEquals(600,BatchMath.duration(20,120,4,30));}
 @Test void multiplicationCannotWrap(){assertEquals(Long.MAX_VALUE,BatchMath.multiply(Long.MAX_VALUE,1024));assertEquals(4096,BatchMath.multiply(4,1024));}
 @Test void dependencyOrderDoesNotMatter(){var req=Map.of("c",Set.of("b"),"b",Set.of("a"),"a",Set.of("main"));assertEquals(Set.of("a","b","c"),AttachmentGraph.resolve(Set.of("c","b","a"),req,Map.of()));assertEquals(Set.of(),AttachmentGraph.resolve(Set.of("b","c"),req,Map.of()));}
 @Test void asymmetricConflictDisablesBothAndDependents(){assertEquals(Set.of(),AttachmentGraph.resolve(Set.of("a","b","c"),Map.of("a",Set.of("main"),"b",Set.of("main"),"c",Set.of("a")),Map.of("a",Set.of("b"))));}
 @Test void cyclicAndUnknownDependenciesRejected(){assertThrows(IllegalArgumentException.class,()->AttachmentGraph.validate(Map.of("a",Set.of("b"),"b",Set.of("a")),Map.of()));assertThrows(IllegalArgumentException.class,()->AttachmentGraph.validate(Map.of("a",Set.of("missing")),Map.of()));}
 @Test void unrelatedAttachmentRemainsEnabled(){assertEquals(Set.of("independent"),AttachmentGraph.resolve(Set.of("a","b","independent"),Map.of("a",Set.of(),"b",Set.of(),"independent",Set.of()),Map.of("a",Set.of("b"))));}
}
