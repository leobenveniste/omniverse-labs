import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:provider/provider.dart';
import '../models/help_alert_model.dart';
import '../services/auth_service.dart';
import '../services/help_alert_service.dart';

/// Banner persistente en la parte superior cuando existe una alerta de ayuda
/// activa en el evento en curso del usuario.
class HelpAlertBanner extends StatelessWidget {
  final HelpAlertModel alert;
  final bool isSender;
  final VoidCallback onTap;

  const HelpAlertBanner({
    super.key,
    required this.alert,
    required this.isSender,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final errorColor = theme.colorScheme.error;

    return SafeArea(
      bottom: false,
      child: Padding(
        padding: const EdgeInsets.fromLTRB(16, 8, 16, 4),
        child: Material(
          color: errorColor,
          borderRadius: BorderRadius.circular(16),
          elevation: 6,
          child: InkWell(
            onTap: onTap,
            borderRadius: BorderRadius.circular(16),
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
              child: Row(
                children: [
                  const Icon(
                    Icons.emergency_share_rounded,
                    color: Colors.white,
                    size: 24,
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Text(
                          isSender
                              ? 'Tu alerta de ayuda está activa'
                              : 'Ayuda urgente: ${alert.senderName}',
                          style: const TextStyle(
                            color: Colors.white,
                            fontWeight: FontWeight.w700,
                            fontSize: 14,
                          ),
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                        ),
                        const SizedBox(height: 2),
                        Text(
                          alert.note?.isNotEmpty == true
                              ? alert.note!
                              : '${alert.eventName} · ${alert.respondingUserIds.length} en camino',
                          style: TextStyle(
                            color: Colors.white.withValues(alpha: 0.92),
                            fontWeight: FontWeight.w400,
                            fontSize: 12,
                          ),
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                        ),
                      ],
                    ),
                  ),
                  const SizedBox(width: 8),
                  const Icon(
                    Icons.chevron_right_rounded,
                    color: Colors.white,
                    size: 24,
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}

/// Sheet no bloqueante para el emisor luego de disparar la alerta urgente.
/// Permite agregar contexto rápido sin haber frenado el envío inmediato.
Future<void> showHelpAlertSenderSheet(
  BuildContext context, {
  required HelpAlertModel alert,
  required int recipientCount,
  bool alreadyActive = false,
}) {
  return showModalBottomSheet<void>(
    context: context,
    isScrollControlled: true,
    useSafeArea: true,
    shape: const RoundedRectangleBorder(
      borderRadius: BorderRadius.vertical(top: Radius.circular(24)),
    ),
    builder: (ctx) => _HelpAlertSenderSheet(
      alertId: alert.id,
      recipientCount: recipientCount,
      alreadyActive: alreadyActive,
    ),
  );
}

class _HelpAlertSenderSheet extends StatefulWidget {
  final String alertId;
  final int recipientCount;
  final bool alreadyActive;

  const _HelpAlertSenderSheet({
    required this.alertId,
    required this.recipientCount,
    required this.alreadyActive,
  });

  @override
  State<_HelpAlertSenderSheet> createState() => _HelpAlertSenderSheetState();
}

class _HelpAlertSenderSheetState extends State<_HelpAlertSenderSheet> {
  static const List<String> _quickNotes = [
    'Estoy en barra',
    'Entrada / Puerta',
    'Emergencia médica',
    'Necesito relevo',
  ];

  final TextEditingController _noteController = TextEditingController();
  bool _noteSaved = false;

  @override
  void dispose() {
    _noteController.dispose();
    super.dispose();
  }

  Future<void> _sendNote(String text) async {
    final trimmed = text.trim();
    if (trimmed.isEmpty) return;
    HapticFeedback.lightImpact();
    await context.read<HelpAlertService>().updateAlertNote(
          widget.alertId,
          trimmed,
        );
    if (!mounted) return;
    setState(() {
      _noteSaved = true;
      _noteController.text = trimmed;
    });
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final helpService = context.watch<HelpAlertService>();
    final authUser = context.watch<AuthService>().currentUser;
    final liveAlert = helpService.activeAlertsForCurrentUser
        .where((a) => a.id == widget.alertId)
        .firstOrNull;

    final bottomInset = MediaQuery.of(context).viewInsets.bottom;

    return Padding(
      padding: EdgeInsets.fromLTRB(24, 16, 24, 24 + bottomInset),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Center(
            child: Container(
              width: 32,
              height: 4,
              decoration: BoxDecoration(
                color: theme.colorScheme.onSurface.withValues(alpha: 0.24),
                borderRadius: BorderRadius.circular(2),
              ),
            ),
          ),
          const SizedBox(height: 16),
          Row(
            children: [
              Container(
                width: 40,
                height: 40,
                decoration: BoxDecoration(
                  color: theme.colorScheme.error.withValues(alpha: 0.16),
                  shape: BoxShape.circle,
                ),
                child: Icon(
                  Icons.sos_rounded,
                  color: theme.colorScheme.error,
                  size: 24,
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      widget.alreadyActive
                          ? 'Tu alerta sigue activa'
                          : '¡Alerta de ayuda enviada!',
                      style: theme.textTheme.titleMedium?.copyWith(
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                    const SizedBox(height: 2),
                    Text(
                      widget.recipientCount > 0
                          ? 'Notificando a ${widget.recipientCount} compañeros del evento'
                          : 'Alerta registrada en el evento en curso',
                      style: theme.textTheme.bodySmall?.copyWith(
                        color: theme.colorScheme.onSurfaceVariant,
                      ),
                    ),
                  ],
                ),
              ),
            ],
          ),
          if (liveAlert != null &&
              liveAlert.respondingUserNames.isNotEmpty) ...[
            const SizedBox(height: 16),
            Container(
              padding: const EdgeInsets.all(12),
              decoration: BoxDecoration(
                color: theme.colorScheme.primary.withValues(alpha: 0.12),
                borderRadius: BorderRadius.circular(12),
              ),
              child: Text(
                'En camino: ${liveAlert.respondingUserNames.join(', ')}',
                style: theme.textTheme.bodyMedium?.copyWith(
                  fontWeight: FontWeight.w600,
                  color: theme.colorScheme.primary,
                ),
              ),
            ),
          ],
          const SizedBox(height: 16),
          Text(
            'Podés sumar ubicación o detalle rápido (opcional):',
            style: theme.textTheme.bodySmall?.copyWith(
              fontWeight: FontWeight.w600,
              color: theme.colorScheme.onSurfaceVariant,
            ),
          ),
          const SizedBox(height: 8),
          Wrap(
            spacing: 8,
            runSpacing: 8,
            children: _quickNotes.map((chip) {
              return ActionChip(
                label: Text(chip),
                onPressed: () => _sendNote(chip),
              );
            }).toList(),
          ),
          const SizedBox(height: 12),
          Row(
            children: [
              Expanded(
                child: TextField(
                  controller: _noteController,
                  textInputAction: TextInputAction.send,
                  onSubmitted: _sendNote,
                  decoration: const InputDecoration(
                    hintText: 'Ej: Sector VIP, necesito botiquín...',
                    isDense: true,
                  ),
                ),
              ),
              const SizedBox(width: 8),
              FilledButton(
                onPressed: () => _sendNote(_noteController.text),
                child: Text(_noteSaved ? 'Actualizado' : 'Enviar'),
              ),
            ],
          ),
          const SizedBox(height: 16),
          Row(
            children: [
              Expanded(
                child: OutlinedButton.icon(
                  onPressed: authUser == null
                      ? null
                      : () async {
                          await helpService.resolveAlert(
                            widget.alertId,
                            authUser,
                          );
                          if (context.mounted) Navigator.of(context).pop();
                        },
                  icon: const Icon(Icons.check_circle_outline_rounded),
                  label: const Text('Marcar resuelta'),
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: FilledButton.tonal(
                  onPressed: () => Navigator.of(context).pop(),
                  child: const Text('Cerrar'),
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

/// Modal urgente mostrado a los compañeros del evento cuando reciben una alerta.
Future<void> showHelpAlertIncomingDialog(
  BuildContext context, {
  required HelpAlertModel initialAlert,
}) {
  return showDialog<void>(
    context: context,
    barrierDismissible: true,
    builder: (ctx) => _HelpAlertIncomingDialog(alertId: initialAlert.id),
  );
}

class _HelpAlertIncomingDialog extends StatelessWidget {
  final String alertId;

  const _HelpAlertIncomingDialog({required this.alertId});

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final helpService = context.watch<HelpAlertService>();
    final authUser = context.watch<AuthService>().currentUser;
    final alert = helpService.activeAlertsForCurrentUser
        .where((a) => a.id == alertId)
        .firstOrNull;

    if (alert == null) {
      return AlertDialog(
        title: const Text('Alerta resuelta'),
        content: const Text('Esta solicitud de ayuda ya fue marcada como resuelta.'),
        actions: [
          FilledButton(
            onPressed: () => Navigator.of(context).pop(),
            child: const Text('Entendido'),
          ),
        ],
      );
    }

    final isResponding =
        authUser != null && alert.isUserResponding(authUser.id);
    final errorColor = theme.colorScheme.error;

    return AlertDialog(
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(24)),
      icon: Container(
        width: 56,
        height: 56,
        decoration: BoxDecoration(
          color: errorColor.withValues(alpha: 0.16),
          shape: BoxShape.circle,
        ),
        child: Icon(Icons.sos_rounded, color: errorColor, size: 32),
      ),
      title: Text(
        '¡Pedido de ayuda urgente!',
        textAlign: TextAlign.center,
        style: theme.textTheme.titleLarge?.copyWith(
          fontWeight: FontWeight.w700,
        ),
      ),
      content: Column(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Text(
            alert.senderName,
            textAlign: TextAlign.center,
            style: theme.textTheme.titleMedium?.copyWith(
              fontWeight: FontWeight.w700,
            ),
          ),
          const SizedBox(height: 4),
          Text(
            alert.partnerName != null
                ? '${alert.eventName} · Pareja: ${alert.partnerName}'
                : alert.eventName,
            textAlign: TextAlign.center,
            style: theme.textTheme.bodySmall?.copyWith(
              color: theme.colorScheme.onSurfaceVariant,
            ),
          ),
          if (alert.note?.isNotEmpty == true) ...[
            const SizedBox(height: 16),
            Container(
              padding: const EdgeInsets.all(12),
              decoration: BoxDecoration(
                color: errorColor.withValues(alpha: 0.1),
                borderRadius: BorderRadius.circular(12),
                border: Border.all(color: errorColor.withValues(alpha: 0.3)),
              ),
              child: Text(
                alert.note!,
                textAlign: TextAlign.center,
                style: theme.textTheme.bodyMedium?.copyWith(
                  fontWeight: FontWeight.w600,
                ),
              ),
            ),
          ],
          if (alert.respondingUserNames.isNotEmpty) ...[
            const SizedBox(height: 16),
            Text(
              'En camino: ${alert.respondingUserNames.join(', ')}',
              textAlign: TextAlign.center,
              style: theme.textTheme.bodySmall?.copyWith(
                color: theme.colorScheme.primary,
                fontWeight: FontWeight.w600,
              ),
            ),
          ],
        ],
      ),
      actionsPadding: const EdgeInsets.fromLTRB(24, 0, 24, 24),
      actions: [
        Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            FilledButton.icon(
              style: FilledButton.styleFrom(
                backgroundColor:
                    isResponding ? theme.colorScheme.primary : errorColor,
                foregroundColor: Colors.white,
                minimumSize: const Size.fromHeight(48),
              ),
              onPressed: authUser == null || isResponding
                  ? null
                  : () async {
                      HapticFeedback.mediumImpact();
                      await helpService.markOnMyWay(alert.id, authUser);
                    },
              icon: Icon(
                isResponding
                    ? Icons.check_rounded
                    : Icons.directions_run_rounded,
              ),
              label: Text(
                isResponding ? 'Ya confirmaste que vas' : 'Voy en camino',
              ),
            ),
            const SizedBox(height: 8),
            OutlinedButton(
              style: OutlinedButton.styleFrom(
                minimumSize: const Size.fromHeight(44),
              ),
              onPressed: authUser == null
                  ? null
                  : () async {
                      await helpService.resolveAlert(alert.id, authUser);
                      if (context.mounted) Navigator.of(context).pop();
                    },
              child: const Text('Marcar resuelta'),
            ),
          ],
        ),
      ],
    );
  }
}
