import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:nexo_red/main.dart';

void main() {
  testWidgets('shows the NEXO RED chats and device identity', (tester) async {
    SharedPreferences.setMockInitialValues({});
    await tester.pumpWidget(const NexoRedApp());
    await tester.pumpAndSettle();

    expect(find.text('Tus conversaciones'), findsOneWidget);
    expect(find.text('Tu código de NEXO RED'), findsOneWidget);
  });
}
