package dev.muns.opensuboverlay;
final class AudioExperiment {
 static final int[] THRESHOLDS={35,40,50,55,60};
 static final int[] SILENCE_MS={150,200,250,350,500};
 static int choice(int x,int[] allowed,int fallback){for(int v:allowed)if(v==x)return x;return fallback;}
}
