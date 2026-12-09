import * as THREE from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import { OrbitControls } from 'three/addons/controls/OrbitControls.js';

const container = document.getElementById('venue-3d-canvas');
const infoCard = document.getElementById('zone-info-card');

function escapeHtml(str) {
    if (str == null) return '';
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

if (container) {
    const venueId = container.dataset.venueId;
    const modelUrl = container.dataset.modelUrl;
    const contextPath = container.dataset.contextPath || '';

    const scene = new THREE.Scene();
    scene.background = new THREE.Color(0xf4f6f9);

    const width = container.clientWidth || 640;
    const height = container.clientHeight || 420;
    const camera = new THREE.PerspectiveCamera(45, width / height, 0.1, 200);
    camera.position.set(0, 8, 14);

    const renderer = new THREE.WebGLRenderer({ antialias: true });
    renderer.setSize(width, height);
    renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
    container.appendChild(renderer.domElement);

    const controls = new OrbitControls(camera, renderer.domElement);
    controls.enableDamping = true;
    controls.maxPolarAngle = Math.PI / 2.1;

    scene.add(new THREE.AmbientLight(0xffffff, 1.3));
    const dirLight = new THREE.DirectionalLight(0xffffff, 1.0);
    dirLight.position.set(10, 20, 10);
    scene.add(dirLight);

    let modelRoot = null;
    let selectedMesh = null;
    let originalEmissive = null;

    const loader = new GLTFLoader();
    loader.load(
        modelUrl,
        (gltf) => {
            modelRoot = gltf.scene;
            scene.add(modelRoot);
        },
        undefined,
        () => {
            if (infoCard) {
                infoCard.innerHTML = '<h4>3D Preview Unavailable</h4><p>Could not load the 3D floorplan model for this venue.</p>';
            }
        }
    );

    // Layer visibility toggles (patterned after anatomy-atlas-3d)
    document.querySelectorAll('.layer-toggles input[data-layer]').forEach((checkbox) => {
        checkbox.addEventListener('change', () => {
            if (!modelRoot) return;
            const prefix = checkbox.dataset.layer.toLowerCase();
            modelRoot.traverse((child) => {
                if (child.isMesh && child.name.toLowerCase().startsWith(prefix)) {
                    child.visible = checkbox.checked;
                }
            });
        });
    });

    // Raycast click to query /api/venue-hotspot
    const raycaster = new THREE.Raycaster();
    const pointer = new THREE.Vector2();

    renderer.domElement.addEventListener('click', async (event) => {
        if (!modelRoot) return;

        const rect = renderer.domElement.getBoundingClientRect();
        pointer.x = ((event.clientX - rect.left) / rect.width) * 2 - 1;
        pointer.y = -((event.clientY - rect.top) / rect.height) * 2 + 1;

        raycaster.setFromCamera(pointer, camera);
        const hits = raycaster.intersectObjects(modelRoot.children, true).filter((h) => h.object.visible);

        if (hits.length === 0) return;

        const mesh = hits[0].object;

        if (selectedMesh && selectedMesh.material && selectedMesh.material.emissive && originalEmissive) {
            selectedMesh.material.emissive.copy(originalEmissive);
        }
        selectedMesh = mesh;
        if (mesh.material && mesh.material.emissive) {
            originalEmissive = mesh.material.emissive.clone();
            mesh.material.emissive.setHex(0x2563eb);
        } else {
            originalEmissive = null;
        }

        const safeMeshName = escapeHtml(mesh.name || 'Unnamed Zone');
        infoCard.innerHTML = `<p>Loading details for <strong>${safeMeshName}</strong>...</p>`;

        try {
            const url = `${contextPath}/api/venue-hotspot?venueId=${encodeURIComponent(venueId)}&mesh=${encodeURIComponent(mesh.name)}`;
            const res = await fetch(url);
            if (!res.ok) {
                infoCard.innerHTML = `<h4>${safeMeshName}</h4><p>Standard venue area included in base booking.</p>`;
                return;
            }
            const zone = await res.json();
            infoCard.innerHTML = `
                <span class="status-pill">${escapeHtml(zone.zoneType || 'ZONE')}</span>
                <h4>${escapeHtml(zone.zoneTitle)}</h4>
                <p>${escapeHtml(zone.description || '')}</p>
                <ul>
                    <li><strong>Zone Capacity:</strong> ${Number(zone.capacity || 0)} guests</li>
                    <li><strong>Add-on Rate:</strong> &#8377;${Number(zone.extraHourlyRate || 0).toLocaleString('en-IN')}/hr</li>
                </ul>
            `;
        } catch (err) {
            infoCard.innerHTML = '<p>Unable to load zone details right now.</p>';
        }
    });

    window.addEventListener('resize', () => {
        if (!container.clientWidth || !container.clientHeight) return;
        camera.aspect = container.clientWidth / container.clientHeight;
        camera.updateProjectionMatrix();
        renderer.setSize(container.clientWidth, container.clientHeight);
    });

    function animate() {
        requestAnimationFrame(animate);
        controls.update();
        renderer.render(scene, camera);
    }
    animate();
}
