import java.io.File;
import java.util.HashMap;
import javax.sound.sampled.*;
// 효과음·배경음 (수업 범위 밖 : javax.sound.sampled 의 Clip 사용)
// sound 폴더의 wav 파일을 재생. 소리 장치가 없거나 파일이 없으면 조용히 넘어감
public class Sound
{
	private static HashMap<String, Clip> clips = new HashMap<String, Clip>();  // 한 번 읽은 소리는 다시 씀
	private static Clip music = null;     // 지금 반복 중인 배경음
	private static String musicName = "";

	// 파일 이름으로 소리 꺼내기 (처음이면 파일을 읽음, 실패하면 null)
	private static Clip get( String name ) {
		if ( clips.containsKey( name ) )
			return clips.get( name );
		Clip clip = null;
		try {
			AudioInputStream in = AudioSystem.getAudioInputStream( new File( "sound/" + name ) );
			clip = AudioSystem.getClip();
			clip.open( in );
		} catch ( Exception e ) {
			clip = null;
		}
		clips.put( name, clip );
		return clip;
	}
	// 효과음 한 번 재생 (같은 소리가 재생 중이면 처음부터 다시)
	public static void play( String name ) {
		Clip clip = get( name );
		if ( clip == null )
			return;
		clip.stop();
		clip.setFramePosition( 0 );
		clip.start();
	}
	// 배경음 반복 재생 (이미 같은 배경음이면 그대로 둠)
	public static void loop( String name ) {
		if ( name.equals( musicName ) )
			return;
		stopMusic();
		Clip clip = get( name );
		musicName = name;
		music = clip;
		if ( clip == null )
			return;
		clip.setFramePosition( 0 );
		clip.loop( Clip.LOOP_CONTINUOUSLY );
	}
	// 배경음 멈추기
	public static void stopMusic() {
		if ( music != null )
			music.stop();
		music = null;
		musicName = "";
	}
}
