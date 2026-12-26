package dev.mmcrextra;
import dev.mmcrextra.integration.world.*;
import dev.mmcrextra.integration.client.jei.SensorRowLayout;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;
class WorldSensorTests {
 private static WorldSensorReading sample(String weather,int time){return new WorldSensorReading(weather,"minecraft:overworld",0,time);}
 @Test void firstSampleAndExact6000TickBoundary(){var cache=new WorldSensorCache();var calls=new AtomicInteger();assertTrue(cache.update(50,()->{calls.incrementAndGet();return sample("clear",100);}));for(int tick=51;tick<6050;tick++)assertFalse(cache.update(tick,()->{calls.incrementAndGet();return sample("rain",9000);}));assertEquals(1,calls.get());assertEquals("clear",cache.reading().weather());assertTrue(cache.update(6050,()->{calls.incrementAndGet();return sample("rain",9000);}));assertEquals(2,calls.get());assertEquals("rain",cache.reading().weather());}
 @Test void readingDoesNotPollWorld(){var cache=new WorldSensorCache();cache.update(0,()->sample("clear",0));for(int i=0;i<20000;i++)assertEquals(0,cache.reading().time());}
 @Test void delayedTickSamplesOnceRatherThanCatchUpLoop(){var cache=new WorldSensorCache();cache.update(0,()->sample("clear",0));var count=new AtomicInteger();assertTrue(cache.update(18001,()->{count.incrementAndGet();return sample("rain",18001);}));assertFalse(cache.update(18002,()->{count.incrementAndGet();return sample("clear",18002);}));assertEquals(1,count.get());}
 @Test void gameTimeRollbackDoesNotFreezeCache(){var cache=new WorldSensorCache();cache.update(10000,()->sample("clear",0));assertTrue(cache.update(500,()->sample("thunder",500)));assertEquals("thunder",cache.reading().weather());}
 @Test void daytimeJumpDoesNotChange6000TickSchedule(){var cache=new WorldSensorCache();cache.update(1,()->sample("clear",23999));assertFalse(cache.update(2,()->sample("rain",6000)));assertEquals(23999,cache.reading().time());assertTrue(cache.update(6001,()->sample("rain",6000)));assertEquals(6000,cache.reading().time());}
 @Test void daytimeRangeIncludesBothEndpoints(){for(int t=0;t<24000;t++)assertEquals(t>=6000&&t<=12000,WorldSensorReading.timeInRange(t,6000,12000));}
 @Test void midnightRangeIncludesBothSides(){for(int t=0;t<24000;t++)assertEquals(t>=18000||t<=6000,WorldSensorReading.timeInRange(t,18000,6000));}
 @Test void singleTickAndWholeDayRanges(){for(int t=0;t<24000;t++){assertTrue(WorldSensorReading.timeInRange(t,0,23999));assertEquals(t==6000,WorldSensorReading.timeInRange(t,6000,6000));}}
 @Test void weatherIsExactWithExplicitAlternatives(){var r=sample("thunder",0);assertFalse(r.matches(WorldSensorKind.WEATHER,List.of("rain"),0,23999));assertTrue(r.matches(WorldSensorKind.WEATHER,List.of("rain","thunder"),0,23999));}
 @Test void dimensionUsesFullNamespacedIdentifier(){var r=sample("clear",0);assertFalse(r.matches(WorldSensorKind.DIMENSION,List.of("other:overworld"),0,23999));assertTrue(r.matches(WorldSensorKind.DIMENSION,List.of("minecraft:the_nether","minecraft:overworld"),0,23999));}
 @Test void eachNativeMoonPhaseMatchesOnlyItsValue(){for(int phase=0;phase<8;phase++){var r=new WorldSensorReading("clear","minecraft:overworld",phase,0);for(int wanted=0;wanted<8;wanted++)assertEquals(phase==wanted,r.matches(WorldSensorKind.MOON_PHASE,List.of(""+wanted),0,23999));}}
 @Test void invalidNativeReadingsAreRejected(){assertThrows(IllegalArgumentException.class,()->sample("snow",0));assertThrows(IllegalArgumentException.class,()->sample("clear",24000));assertThrows(IllegalArgumentException.class,()->new WorldSensorReading("clear","minecraft:overworld",8,0));}
 @Test void firstFourShareRowAndFifthWraps(){assertEquals(0,SensorRowLayout.height(0));for(int count=1;count<=4;count++)assertEquals(10,SensorRowLayout.height(count));assertEquals(20,SensorRowLayout.height(5));for(int i=0;i<4;i++)assertEquals(30,SensorRowLayout.cell(i,8,30,138).y());assertEquals(40,SensorRowLayout.cell(4,8,30,138).y());assertEquals(8,SensorRowLayout.cell(4,8,30,138).x());}
 @Test void columnsDoNotOverlapOrExceedNativeWidth(){for(int i=0;i<4;i++){var c=SensorRowLayout.cell(i,8,30,138);assertTrue(c.x()>=8);assertTrue(c.x()+c.width()<=146);if(i<3)assertEquals(c.x()+c.width(),SensorRowLayout.cell(i+1,8,30,138).x());}}
 @Test void hoverOutsideRowDoesNotShowAnyCondition(){for(int i=0;i<5;i++){var c=SensorRowLayout.cell(i,8,30,138);assertFalse(c.contains(c.x()-0.01,c.y()));assertFalse(c.contains(c.x()+c.width(),c.y()));assertFalse(c.contains(c.x(),c.y()-0.01));assertFalse(c.contains(c.x(),c.y()+c.height()));assertTrue(c.contains(c.x()+0.01,c.y()+0.01));}}

 @Test void sparseGroupsUseFullRowWithoutStealingHits() {
  for(int count=1; count<=5; ++count) {
   for(int i=0;i<count;++i) {
    var cell=SensorRowLayout.cell(i,count,8,30,137);
    assertTrue(cell.contains(cell.x()+0.5,cell.y()+0.5));
    if(i+1==count||i%4==3) assertEquals(145,cell.x()+cell.width());
    else assertEquals(cell.x()+cell.width(), SensorRowLayout.cell(i+1,count,8,30,137).x());
    for(int j=0;j<count;j++) if(i!=j)
      assertFalse(SensorRowLayout.cell(j,count,8,30,137).contains(cell.x()+0.5,cell.y()+0.5));
   }
  }
 }
}
