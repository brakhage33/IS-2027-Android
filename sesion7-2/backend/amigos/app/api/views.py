from flask import jsonify, request
from . import api
from app.models import Amigo
from app import db

@api.route('/amigos', methods=['GET'])
def get_amigos():
    amigos = Amigo.query.all()
    return jsonify([{'id': a.id, 'name': a.name, 'longi': a.longi, 'lati': a.lati, 'device': a.device} for a in amigos])

@api.route('/devices', methods=['GET'])
def get_devices():
    devices_query = Amigo.query.with_entities(Amigo.device).filter(
        Amigo.device.isnot(None), 
        Amigo.device != ''
    ).distinct().all()
    return jsonify([d[0] for d in devices_query])
@api.route('/amigo/<int:id>', methods=['PUT'])
def update_amigo(id):
    """
    Actualiza la posicion (lati/longi) y/o el token de dispositivo (device)
    del amigo indicado. Recibe un JSON con los campos a modificar.
    """
    amigo = Amigo.query.get_or_404(id)
    data = request.get_json(silent=True) or {}

    if 'lati' in data:
        amigo.lati = str(data['lati'])
    if 'longi' in data:
        amigo.longi = str(data['longi'])
    if 'device' in data:
        amigo.device = data['device']

    db.session.commit()
    return jsonify({'id': amigo.id, 'name': amigo.name,
                    'longi': amigo.longi, 'lati': amigo.lati,
                    'device': amigo.device})

@api.route('/amigo/byName/<name>', methods=['GET'])
def get_amigo_by_name(name):
    """Devuelve el amigo cuyo nombre coincide, o 404 si no existe."""
    amigo = Amigo.query.filter_by(name=name).first()
    if amigo is None:
        return jsonify({'error': 'No existe un amigo con ese nombre'}), 404
    return jsonify({'id': amigo.id, 'name': amigo.name,
                    'longi': amigo.longi, 'lati': amigo.lati,
                    'device': amigo.device})
