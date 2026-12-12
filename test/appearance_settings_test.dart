import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:nexo_red/main.dart';

void main() {
  setUp(() {
    SharedPreferences.setMockInitialValues({});
    NexoAppearance.wallpaperIndex.value = 0;
  });

  test('restores a saved wallpaper choice', () async {
    SharedPreferences.setMockInitialValues({
      'nexo_red.appearance.wallpaper.v1': 2,
    });

    await NexoAppearance.load();

    expect(NexoAppearance.wallpaperIndex.value, 2);
    expect(NexoAppearance.current.name, 'Lavanda');
  });

  test('persists a wallpaper choice for the next launch', () async {
    await NexoAppearance.setWallpaper(1);

    final preferences = await SharedPreferences.getInstance();
    expect(
      preferences.getInt('nexo_red.appearance.wallpaper.v1'),
      1,
    );
    expect(NexoAppearance.current.name, 'Océano');
  });

  test('rejects an invalid wallpaper index', () async {
    await expectLater(
      NexoAppearance.setWallpaper(-1),
      throwsRangeError,
    );
    await expectLater(
      NexoAppearance.setWallpaper(NexoAppearance.wallpapers.length),
      throwsRangeError,
    );
  });
}
