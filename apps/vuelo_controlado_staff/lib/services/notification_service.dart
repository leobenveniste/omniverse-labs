import 'dart:async';
import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:firebase_messaging/firebase_messaging.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter_local_notifications/flutter_local_notifications.dart';

/// Handler de mensajes FCM en segundo plano (debe ser función top-level).
@pragma('vm:entry-point')
Future<void> firebaseMessagingBackgroundHandler(RemoteMessage message) async {
  // En segundo plano, Android/iOS muestran automáticamente la notificación
  // del payload `notification` en el canal `help_alerts_channel`.
}

/// Servicio encargado de inicializar FCM, el canal de notificaciones urgentes
/// en Android/iOS y sincronizar el token del dispositivo en `fcm_tokens/{userId}`.
class NotificationService {
  static const String helpAlertsChannelId = 'help_alerts_channel';
  static const String helpAlertsChannelName = 'Alertas de Ayuda Urgente';
  static const String helpAlertsChannelDescription =
      'Notificaciones de emergencia enviadas por miembros del staff durante un evento en curso.';

  final FirebaseFirestore _firestore;
  final FirebaseMessaging _messaging;
  final FlutterLocalNotificationsPlugin _localNotifications;

  bool _initialized = false;
  String? _registeredUserId;
  String? _currentToken;
  StreamSubscription<String>? _tokenRefreshSub;
  StreamSubscription<RemoteMessage>? _foregroundMessageSub;

  NotificationService({
    FirebaseFirestore? firestore,
    FirebaseMessaging? messaging,
    FlutterLocalNotificationsPlugin? localNotifications,
  })  : _firestore = firestore ?? FirebaseFirestore.instance,
        _messaging = messaging ?? FirebaseMessaging.instance,
        _localNotifications =
            localNotifications ?? FlutterLocalNotificationsPlugin();

  Future<void> init() async {
    if (_initialized || kIsWeb) return;
    _initialized = true;

    try {
      const androidInit = AndroidInitializationSettings('@mipmap/ic_launcher');
      const darwinInit = DarwinInitializationSettings(
        requestAlertPermission: false,
        requestBadgePermission: false,
        requestSoundPermission: false,
      );
      const initSettings = InitializationSettings(
        android: androidInit,
        iOS: darwinInit,
        macOS: darwinInit,
      );

      await _localNotifications.initialize(initSettings);

      // Crear canal de alta prioridad en Android para alertas urgentes
      const androidChannel = AndroidNotificationChannel(
        helpAlertsChannelId,
        helpAlertsChannelName,
        description: helpAlertsChannelDescription,
        importance: Importance.max,
        playSound: true,
        enableVibration: true,
      );

      final androidPlugin =
          _localNotifications.resolvePlatformSpecificImplementation<
              AndroidFlutterLocalNotificationsPlugin>();
      await androidPlugin?.createNotificationChannel(androidChannel);
      await androidPlugin?.requestNotificationsPermission();

      await _messaging.requestPermission(
        alert: true,
        badge: true,
        sound: true,
        criticalAlert: true,
      );

      await _messaging.setForegroundNotificationPresentationOptions(
        alert: true,
        badge: true,
        sound: true,
      );

      _foregroundMessageSub = FirebaseMessaging.onMessage.listen(
        _handleForegroundMessage,
      );

      _tokenRefreshSub = _messaging.onTokenRefresh.listen((newToken) {
        _currentToken = newToken;
        if (_registeredUserId != null) {
          _saveTokenForUser(_registeredUserId!, newToken);
        }
      });
    } catch (e) {
      debugPrint('NotificationService init notice: $e');
    }
  }

  Future<void> _handleForegroundMessage(RemoteMessage message) async {
    final notification = message.notification;
    if (notification == null) return;

    try {
      await _localNotifications.show(
        notification.hashCode,
        notification.title,
        notification.body,
        const NotificationDetails(
          android: AndroidNotificationDetails(
            helpAlertsChannelId,
            helpAlertsChannelName,
            channelDescription: helpAlertsChannelDescription,
            importance: Importance.max,
            priority: Priority.max,
            playSound: true,
            enableVibration: true,
            category: AndroidNotificationCategory.alarm,
          ),
          iOS: DarwinNotificationDetails(
            presentAlert: true,
            presentBadge: true,
            presentSound: true,
            interruptionLevel: InterruptionLevel.timeSensitive,
          ),
        ),
      );
    } catch (e) {
      debugPrint('Error mostrando notificación local: $e');
    }
  }

  /// Registra el token FCM actual del dispositivo para el usuario autenticado.
  Future<void> registerUser(String userId) async {
    if (kIsWeb) return;
    _registeredUserId = userId;
    try {
      await init();
      final token = await _messaging.getToken();
      if (token != null && token.isNotEmpty) {
        _currentToken = token;
        await _saveTokenForUser(userId, token);
      }
    } catch (e) {
      debugPrint('NotificationService registerUser notice: $e');
    }
  }

  /// Elimina el token actual del dispositivo al cerrar sesión.
  Future<void> unregisterCurrentUser() async {
    final userId = _registeredUserId;
    final token = _currentToken;
    _registeredUserId = null;

    if (userId == null || token == null || kIsWeb) return;
    try {
      await _firestore.collection('fcm_tokens').doc(userId).update({
        'tokens': FieldValue.arrayRemove([token]),
        'updatedAt': DateTime.now().toIso8601String(),
      });
    } catch (e) {
      debugPrint('NotificationService unregister notice: $e');
    }
  }

  Future<void> _saveTokenForUser(String userId, String token) async {
    try {
      await _firestore.collection('fcm_tokens').doc(userId).set({
        'userId': userId,
        'tokens': FieldValue.arrayUnion([token]),
        'updatedAt': DateTime.now().toIso8601String(),
      }, SetOptions(merge: true));
    } catch (e) {
      debugPrint('NotificationService saveToken notice: $e');
    }
  }

  void dispose() {
    _tokenRefreshSub?.cancel();
    _foregroundMessageSub?.cancel();
  }
}
