import 'package:flutter/material.dart';

import 'app/nox_app.dart';
import 'core/di/service_locator.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  ServiceLocator.initialize();
  runApp(const NoxCompanionApp());
}
