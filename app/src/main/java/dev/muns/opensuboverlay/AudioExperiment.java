package dev.muns.opensuboverlay;
final class AudioExperiment {
 static final int[] THRESHOLDS={35,40,50,55,60};
 static final int[] SILENCE_MS={150,200,250,350,500};
 static final int[] FIRST_MS={400,600,800};
 static final int[] INTERVAL_MS={300,500};
 static final int[] PREROLL_MS={0,200,300};
 static final int[] MAX_SPEECH_S={4,6,8,10};
 static final int[] THREADS={2,3,4,6};
 static final int[] ASR_MODELS={0,1};
 static final int[] FILTERS={0,1,2};
 static int choice(int x,int[] allowed,int fallback){for(int v:allowed)if(v==x)return x;return fallback;}
}
